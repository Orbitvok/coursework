package com.carrental.converter;

import com.carrental.dto.CarResponse;
import com.carrental.entity.Car;
import com.carrental.entity.CarStatus;
import com.carrental.repository.CarStatusIntervalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CarConverter implements Converter<Car, CarResponse> {

    private final CarStatusIntervalRepository statusIntervalRepository;

    @Override
    public CarResponse convert(Car car) {
        // Определяем актуальный статус: смотрим активные интервалы на текущий момент.
        // Если есть интервал (например RESERVED из брони или REPAIR от менеджера) —
        // показываем его, иначе берём сохранённый car.currentStatus.
        CarStatus effectiveStatus = statusIntervalRepository
                .findActiveAt(car.getId(), LocalDateTime.now())
                .stream()
                .map(i -> i.getStatus())
                .findFirst()
                .orElse(car.getCurrentStatus());

        return CarResponse.builder()
                .id(car.getId())
                .manufacturer(car.getModel().getManufacturer().getName())
                .model(car.getModel().getName())
                .bodyType(car.getModel().getBodyType().getName())
                .licensePlate(car.getLicensePlate())
                .color(car.getColor())
                .manufactureYear(car.getManufactureYear())
                .seats(car.getModel().getSeats())
                .pricePerDay(car.getPricePerDay())
                .photo(car.getPhoto() != null ? "/uploads/cars/" + car.getPhoto() : null)
                .currentStatus(effectiveStatus)
                .mileageKm(car.getMileageKm())
                .build();
    }
}
