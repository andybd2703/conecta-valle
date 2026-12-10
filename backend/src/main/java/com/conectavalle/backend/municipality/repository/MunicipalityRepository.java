package com.conectavalle.backend.municipality.repository;

import com.conectavalle.backend.municipality.entity.Municipality;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MunicipalityRepository
        extends JpaRepository<Municipality, String> {

    List<Municipality> findAllByActiveTrueOrderByNameAsc();

    Optional<Municipality> findByCodeAndActiveTrue(String code);
}