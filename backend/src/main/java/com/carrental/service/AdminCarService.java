package com.carrental.service;

import com.carrental.converter.CarConverter;
import com.carrental.dto.CarModelResponse;
import com.carrental.dto.CarResponse;
import com.carrental.dto.CarStateResponse;
import com.carrental.dto.CreateCarRequest;
import com.carrental.dto.UpdateCarRequest;
import com.carrental.entity.*;
import com.carrental.exception.ApiException;
import com.carrental.repository.BookingRepository;
import com.carrental.repository.CarModelRepository;
import com.carrental.repository.CarRepository;
import com.carrental.repository.CarStatusIntervalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdminCarService {

    private final CarRepository carRepository;
    private final CarModelRepository carModelRepository;
    private final BookingRepository bookingRepository;
    private final CarStatusIntervalRepository statusIntervalRepository;
    private final CarConverter carConverter;
    private final FileStorageService fileStorageService;

    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES = List.of(
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.CONFIRMED,
            BookingStatus.ACTIVE
    );

    @Transactional
    public CarResponse create(CreateCarRequest request) {
        CarModel model = carModelRepository.findById(request.getModelId())
                .orElseThrow(() -> ApiException.notFound("Модель не найдена"));

        Car car = Car.builder()
                .model(model)
                .licensePlate(request.getLicensePlate())
                .color(request.getColor())
                .manufactureYear(request.getManufactureYear())
                .pricePerDay(request.getPricePerDay())
                .mileageKm(request.getMileageKm())
                .currentStatus(CarStatus.AVAILABLE)
                .build();
        car = carRepository.save(car);
        return carConverter.convert(car);
    }

    @Transactional
    public CarResponse update(Long id, UpdateCarRequest request) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Автомобиль не найден"));
        if (request.getPricePerDay() != null) {
            car.setPricePerDay(request.getPricePerDay());
        }
        if (request.getColor() != null && !request.getColor().isBlank()) {
            car.setColor(request.getColor());
        }
        if (request.getMileageKm() != null) {
            car.setMileageKm(request.getMileageKm());
        }
        carRepository.save(car);
        return carConverter.convert(car);
    }

    @Transactional
    public CarResponse uploadPhoto(Long id, MultipartFile file) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Автомобиль не найден"));
        String oldPhoto = car.getPhoto();
        String relativePath = fileStorageService.saveCarPhoto(file);
        car.setPhoto(relativePath);
        carRepository.save(car);
        fileStorageService.deleteCarPhotoIfLocal(oldPhoto);
        return carConverter.convert(car);
    }

    @Transactional
    public void delete(Long id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Автомобиль не найден"));

        List<Booking> active = bookingRepository.findOverlappingBookings(
                id, ACTIVE_BOOKING_STATUSES, LocalDate.now(), LocalDate.of(2100, 1, 1));
        if (!active.isEmpty()) {
            throw ApiException.conflict(
                    "Нельзя удалить автомобиль с активными бронированиями. Сначала отмените брони.");
        }
        String photo = car.getPhoto();
        carRepository.delete(car);
        fileStorageService.deleteCarPhotoIfLocal(photo);
    }

    @Transactional(readOnly = true)
    public CarStateResponse getState(Long id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Автомобиль не найден"));

        String description = car.getModel().getManufacturer().getName()
                + " " + car.getModel().getName()
                + " (" + car.getColor() + ", " + car.getManufactureYear() + ")";

        Optional<Booking> activeBooking = bookingRepository.findOverlappingBookings(
                        id, ACTIVE_BOOKING_STATUSES, LocalDate.now(), LocalDate.now())
                .stream().findFirst();

        CarStateResponse.ActiveBookingDto activeDto = activeBooking.map(b ->
                CarStateResponse.ActiveBookingDto.builder()
                        .bookingId(b.getId())
                        .clientName(b.getClient().getFirstName() + " " + b.getClient().getLastName())
                        .status(b.getStatus())
                        .startDate(b.getStartDate())
                        .endDate(b.getEndDate())
                        .totalAmount(b.getTotalAmount())
                        .build()
        ).orElse(null);

        List<CarStateResponse.StatusIntervalDto> intervals =
                statusIntervalRepository.findByCarIdOrderByStartDateDesc(id).stream()
                        .limit(10)
                        .map(this::toIntervalDto)
                        .toList();

        return CarStateResponse.builder()
                .carId(car.getId())
                .description(description)
                .licensePlate(car.getLicensePlate())
                .currentStatus(car.getCurrentStatus())
                .pricePerDay(car.getPricePerDay())
                .mileageKm(car.getMileageKm())
                .activeBooking(activeDto)
                .recentIntervals(intervals)
                .build();
    }

    @Transactional(readOnly = true)
    public List<CarModelResponse> getAllModels() {
        return carModelRepository.findAll().stream()
                .map(m -> CarModelResponse.builder()
                        .id(m.getId())
                        .manufacturer(m.getManufacturer().getName())
                        .name(m.getName())
                        .bodyType(m.getBodyType().getName())
                        .seats(m.getSeats())
                        .build())
                .toList();
    }

    private CarStateResponse.StatusIntervalDto toIntervalDto(CarStatusInterval interval) {
        String createdByName = null;
        if (interval.getCreatedBy() != null) {
            createdByName = interval.getCreatedBy().getFirstName()
                    + " " + interval.getCreatedBy().getLastName();
        }
        return CarStateResponse.StatusIntervalDto.builder()
                .id(interval.getId())
                .status(interval.getStatus())
                .startDate(interval.getStartDate())
                .endDate(interval.getEndDate())
                .note(interval.getNote())
                .createdBy(createdByName)
                .build();
    }
}
