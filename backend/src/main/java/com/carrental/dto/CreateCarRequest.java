package com.carrental.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateCarRequest {

    @NotNull(message = "Модель обязательна")
    private Long modelId;

    @NotBlank(message = "Гос. номер обязателен")
    @Size(max = 20)
    private String licensePlate;

    @NotBlank(message = "Цвет обязателен")
    @Size(max = 30)
    private String color;

    @NotNull(message = "Год выпуска обязателен")
    @Min(value = 1980, message = "Год выпуска некорректен")
    @Max(value = 2100, message = "Год выпуска некорректен")
    private Integer manufactureYear;

    @NotNull(message = "Цена обязательна")
    @DecimalMin(value = "0.01", message = "Цена должна быть положительной")
    private BigDecimal pricePerDay;

    @Min(0)
    private Integer mileageKm;
}
