package com.workshop.repair.infrastructure.persistence;

import com.workshop.repair.application.TechnicianRepository;
import com.workshop.repair.domain.Technician;

import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTechnicianRepository
        implements TechnicianRepository {

    private final ConcurrentHashMap<Long, Technician> technicians =
            new ConcurrentHashMap<>();

    @Override
    public Optional<Technician> findById(long id) {
        return Optional.ofNullable(technicians.get(id));
    }

    @Override
    public Technician save(Technician technician) {
        technicians.put(technician.id(), technician);
        return technician;
    }
        }
