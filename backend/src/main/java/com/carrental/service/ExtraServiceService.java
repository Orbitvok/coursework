package com.carrental.service;

import com.carrental.dto.ExtraServiceResponse;
import com.carrental.entity.ExtraService;
import com.carrental.repository.ExtraServiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExtraServiceService {

    private final ExtraServiceRepository extraServiceRepository;

    public List<ExtraServiceResponse> getActive() {
        return extraServiceRepository.findByActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    private ExtraServiceResponse toResponse(ExtraService e) {
        return ExtraServiceResponse.builder()
                .id(e.getId())
                .name(e.getName())
                .description(e.getDescription())
                .pricePerDay(e.getPricePerDay())
                .build();
    }
}
