package com.workshop.repair.infrastructure.persistence;

import com.workshop.repair.application.TicketRepository;
import com.workshop.repair.domain.ErrorCode;
import com.workshop.repair.domain.Ticket;
import com.workshop.repair.domain.WorkshopException;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.UnaryOperator;

@Repository
public class InMemoryTicketRepository implements TicketRepository {

    private final ConcurrentHashMap<Long, Ticket> tickets =
            new ConcurrentHashMap<>();

    private final AtomicLong sequence = new AtomicLong();

    @Override
    public long nextId() {
        return sequence.incrementAndGet();
    }

    @Override
    public Ticket save(Ticket ticket) {
        tickets.put(ticket.id(), ticket);
        return ticket;
    }

    @Override
    public Optional<Ticket> findById(long id) {
        return Optional.ofNullable(tickets.get(id));
    }

    @Override
    public List<Ticket> findAll() {
        return List.copyOf(tickets.values());
    }

    @Override
    public Ticket update(
            long id,
            UnaryOperator<Ticket> operation
    ) {
        return tickets.compute(id, (key, current) -> {
            if (current == null) {
                throw new WorkshopException(
                        ErrorCode.TICKET_NOT_FOUND,
                        "Ticket not found: " + id
                );
            }

            return operation.apply(current);
        });
    }
}
