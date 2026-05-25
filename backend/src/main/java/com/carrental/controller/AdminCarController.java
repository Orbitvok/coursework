package com.carrental.controller;

import com.carrental.dto.CarModelResponse;
import com.carrental.dto.CarResponse;
import com.carrental.dto.CarStateResponse;
import com.carrental.dto.CreateCarRequest;
import com.carrental.dto.UpdateCarRequest;
import com.carrental.service.AdminCarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/cars")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCarController {

    private final AdminCarService adminCarService;

    @PostMapping
    public CarResponse create(@Valid @RequestBody CreateCarRequest request) {
        return adminCarService.create(request);
    }

    @PutMapping("/{id}")
    public CarResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCarRequest request) {
        return adminCarService.update(id, request);
    }

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CarResponse uploadPhoto(@PathVariable Long id,
                                   @RequestParam("file") MultipartFile file) {
        return adminCarService.uploadPhoto(id, file);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        adminCarService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/state")
    public CarStateResponse getState(@PathVariable Long id) {
        return adminCarService.getState(id);
    }

    @GetMapping("/models")
    public List<CarModelResponse> getAllModels() {
        return adminCarService.getAllModels();
    }
}
