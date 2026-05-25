package com.carrental.controller;

import com.carrental.dto.ExtraServiceResponse;
import com.carrental.service.ExtraServiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/extra-services")
@RequiredArgsConstructor
public class ExtraServiceController {

    private final ExtraServiceService extraServiceService;

    @GetMapping
    public List<ExtraServiceResponse> getActive() {
        return extraServiceService.getActive();
    }
}
