package com.carrental.converter;

import com.carrental.dto.BookingResponse;
import com.carrental.entity.Booking;
import com.carrental.entity.ExtraService;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BookingConverter implements Converter<Booking, BookingResponse> {

    @Override
    public BookingResponse convert(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .carId(booking.getCar().getId())
                .carDescription(booking.getCar().getModel().getManufacturer().getName()
                        + " " + booking.getCar().getModel().getName()
                        + " (" + booking.getCar().getLicensePlate() + ")")
                .clientId(booking.getClient().getId())
                .clientName(booking.getClient().getFirstName() + " " + booking.getClient().getLastName())
                .startDate(booking.getStartDate())
                .endDate(booking.getEndDate())
                .rentalDays(booking.getRentalDays())
                .baseAmount(booking.getBaseAmount())
                .extrasAmount(booking.getExtrasAmount())
                .totalAmount(booking.getTotalAmount())
                .status(booking.getStatus())
                .createdAt(booking.getCreatedAt())
                .extras(booking.getExtraServices().stream()
                        .map(ExtraService::getName)
                        .toList())
                .build();
    }
}
