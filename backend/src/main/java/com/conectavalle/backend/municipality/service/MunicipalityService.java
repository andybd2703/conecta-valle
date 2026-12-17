package com.conectavalle.backend.municipality.service;

import com.conectavalle.backend.municipality.dto.MunicipalityResponse;
import com.conectavalle.backend.municipality.repository.MunicipalityRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MunicipalityService {

    private final MunicipalityRepository municipalityRepository;

    @Transactional(readOnly = true)
    public List<MunicipalityResponse> findAllActive() {

        return municipalityRepository
                .findAllByActiveTrueOrderByNameAsc()
                .stream()
                .map(municipality -> new MunicipalityResponse(
                        municipality.getCode(),
                        municipality.getName()))
                .toList();
    }
}