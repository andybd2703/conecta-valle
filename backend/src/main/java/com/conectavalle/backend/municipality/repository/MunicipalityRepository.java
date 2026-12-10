package com.conectavalle.backend.municipality.repository;

import com.conectavalle.backend.municipality.entity.Municipality;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MunicipalityRepository
        extends JpaRepository<Municipality, String> {

    List<Municipality> findAllByActiveTrueOrderByNameAsc();
}