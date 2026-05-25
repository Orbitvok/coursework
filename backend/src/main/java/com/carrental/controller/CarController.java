package com.carrental.controller;

import com.carrental.dto.CarResponse;
import com.carrental.dto.CarSearchRequest;
import com.carrental.dto.ChangeCarStatusRequest;
import com.carrental.dto.ReferenceResponse;
import com.carrental.service.CarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cars")
@RequiredArgsConstructor
public class CarController {

    private final CarService carService;

    @PostMapping("/search")
    public List<CarResponse> search(@Valid @RequestBody CarSearchRequest request) {
        return carService.search(request);
    }

    @GetMapping
    public List<CarResponse> getAll() {
        return carService.getAll();
    }

    @GetMapping("/{id}")
    public CarResponse getById(@PathVariable Long id) {
        return carService.getById(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public CarResponse changeStatus(@PathVariable Long id,
                                    @Valid @RequestBody ChangeCarStatusRequest request) {
        return carService.changeStatus(id, request);
    }
}

@RestController
@RequestMapping("/api/manufacturers")
@RequiredArgsConstructor
class ManufacturerController {
    private final CarService carService;

    @GetMapping
    public List<ReferenceResponse> getAll() {
        return carService.getManufacturers();
    }
}

@RestController
@RequestMapping("/api/body-types")
@RequiredArgsConstructor
class BodyTypeController {
    private final CarService carService;

    @GetMapping
    public List<ReferenceResponse> getAll() {
        return carService.getBodyTypes();
    }
}
