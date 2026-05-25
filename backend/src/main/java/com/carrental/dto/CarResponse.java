package com.carrental.dto;

import com.carrental.entity.CarStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CarResponse {
    private Long id;
    private String manufacturer;
    private String model;
    private String bodyType;
    private String licensePlate;
    private String color;
    private Integer manufactureYear;
    private Integer seats;
    private BigDecimal pricePerDay;
    private String photo;
    private CarStatus currentStatus;
    private Integer mileageKm;
}
