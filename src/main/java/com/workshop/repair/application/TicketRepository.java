package com.workshop.repair.application;

import com.workshop.repair.domain.Ticket;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

public interface TicketRepository {

    long nextId();

    Ticket save(Ticket ticket);

    Optional<Ticket> findById(long id);

    List<Ticket> findAll();

    Ticket update(long id, UnaryOperator<Ticket> operation);
}
