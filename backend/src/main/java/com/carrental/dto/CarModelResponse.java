package com.carrental.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CarModelResponse {
    private Long id;
    private String manufacturer;
    private String name;
    private String bodyType;
    private Integer seats;

    public String getDescription() {
        return manufacturer + " " + name + " (" + bodyType + ", " + seats + " мест)";
    }
}
