package com.workshop.repair.application;

import com.workshop.repair.domain.Technician;

import java.util.Optional;

public interface TechnicianRepository {

    Optional<Technician> findById(long id);

    Technician save(Technician technician);
}
