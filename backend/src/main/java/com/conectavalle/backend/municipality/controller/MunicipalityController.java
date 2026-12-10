package com.conectavalle.backend.municipality.controller;

import com.conectavalle.backend.municipality.dto.MunicipalityResponse;
import com.conectavalle.backend.municipality.service.MunicipalityService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/municipalities")
@RequiredArgsConstructor
public class MunicipalityController {

    private final MunicipalityService municipalityService;

    @GetMapping
    public List<MunicipalityResponse> findAll() {
        return municipalityService.findAllActive();
    }
}