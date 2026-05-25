package com.carrental.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateCarRequest {

    @DecimalMin(value = "0.01", message = "Цена должна быть положительной")
    private BigDecimal pricePerDay;

    @Size(max = 30)
    private String color;

    @Min(0)
    private Integer mileageKm;
}
