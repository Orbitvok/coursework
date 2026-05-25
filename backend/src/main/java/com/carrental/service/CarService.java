package com.carrental.service;

import com.carrental.converter.CarConverter;
import com.carrental.dto.CarResponse;
import com.carrental.dto.CarSearchRequest;
import com.carrental.dto.ChangeCarStatusRequest;
import com.carrental.dto.ReferenceResponse;
import com.carrental.entity.*;
import com.carrental.exception.ApiException;
import com.carrental.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CarService {

    private final CarRepository carRepository;
    private final CarStatusIntervalRepository statusIntervalRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final BodyTypeRepository bodyTypeRepository;
    private final CurrentUserService currentUserService;
    private final CarConverter carConverter;

    @Transactional(readOnly = true)
    public List<CarResponse> search(CarSearchRequest req) {
        LocalDate start = req.getStartDate();
        LocalDate end = req.getEndDate();
        if (start == null || end == null || end.isBefore(start)) {
            throw ApiException.badRequest("Некорректный диапазон дат");
        }
        if (start.isBefore(LocalDate.now())) {
            throw ApiException.badRequest("Дата начала не может быть в прошлом");
        }
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.atTime(LocalTime.MAX);

        return carRepository.findAvailableCars(
                        start, end, startDt, endDt,
                        req.getManufacturerId(), req.getBodyTypeId(),
                        req.getMinPrice(), req.getMaxPrice())
                .stream()
                .map(carConverter::convert)
                .toList();
    }

    @Transactional(readOnly = true)
    public CarResponse getById(Long id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Автомобиль не найден"));
        return carConverter.convert(car);
    }

    @Transactional(readOnly = true)
    public List<CarResponse> getAll() {
        return carRepository.findAll().stream()
                .map(carConverter::convert)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReferenceResponse> getManufacturers() {
        return manufacturerRepository.findAll().stream()
                .map(m -> new ReferenceResponse(m.getId(), m.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReferenceResponse> getBodyTypes() {
        return bodyTypeRepository.findAll().stream()
                .map(b -> new ReferenceResponse(b.getId(), b.getName()))
                .toList();
    }

    @Transactional
    public CarResponse changeStatus(Long carId, ChangeCarStatusRequest request) {
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> ApiException.notFound("Автомобиль не найден"));

        User manager = currentUserService.getCurrentUser();

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime intervalStart = request.getStartDate() != null ? request.getStartDate() : now;
        LocalDateTime intervalEnd = request.getEndDate();

        // Закрываем открытые интервалы (без endDate)
        statusIntervalRepository.findOpenInterval(carId).ifPresent(open -> {
            open.setEndDate(now);
            statusIntervalRepository.save(open);
        });

        // Закрываем активные интервалы с фиксированной датой окончания (например, RESERVED от брони)
        statusIntervalRepository.findActiveAt(carId, now).forEach(active -> {
            if (active.getEndDate() != null) {
                active.setEndDate(now);
                statusIntervalRepository.save(active);
            }
        });

        CarStatusInterval interval = CarStatusInterval.builder()
                .car(car)
                .status(request.getNewStatus())
                .startDate(intervalStart)
                .endDate(intervalEnd)
                .createdBy(manager)
                .note(request.getNote())
                .build();
        statusIntervalRepository.save(interval);

        car.setCurrentStatus(request.getNewStatus());
        carRepository.save(car);

        return carConverter.convert(car);
    }
}
