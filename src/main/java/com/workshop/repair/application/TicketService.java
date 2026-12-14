
package com.workshop.repair.application;

import com.workshop.repair.domain.ErrorCode;
import com.workshop.repair.domain.Priority;
import com.workshop.repair.domain.Status;
import com.workshop.repair.domain.Ticket;
import com.workshop.repair.domain.WorkshopException;

import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;

public class TicketService {

    private final TicketRepository tickets;
    private final TechnicianRepository technicians;
    private final Clock clock;
    private final Duration normalSla;
    private final Duration urgentSla;

    public TicketService(
            TicketRepository tickets,
            TechnicianRepository technicians,
            Clock clock,
            Duration normalSla,
            Duration urgentSla
    ) {
        this.tickets = tickets;
        this.technicians = technicians;
        this.clock = clock;
        this.normalSla = normalSla;
        this.urgentSla = urgentSla;
    }

    public Ticket create(
            String deviceName,
            String issueDescription,
            Priority priority
    ) {
        Ticket ticket = Ticket.receive(
                tickets.nextId(),
                deviceName,
                issueDescription,
                priority,
                clock.instant(),
                normalSla,
                urgentSla
        );

        return tickets.save(ticket);
    }

    public Ticket get(long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new WorkshopException(
                        ErrorCode.TICKET_NOT_FOUND,
                        "Ticket not found: " + id
                ));
    }

    public List<Ticket> findAll(
            Status status,
            Priority priority
    ) {
        return tickets.findAll().stream()
                .filter(ticket -> status == null
                        || ticket.status() == status)
                .filter(ticket -> priority == null
                        || ticket.priority() == priority)
                .sorted(
                        Comparator.comparingInt(
                                (Ticket ticket) ->
                                        ticket.priority() == Priority.URGENT
                                                ? 0 : 1
                        )
                        .thenComparing(Ticket::receivedAt)
                        .thenComparingLong(Ticket::id)
                )
                .toList();
    }

    public Ticket changeStatus(
            long id,
            Status target,
            Long technicianId,
            String resolution
    ) {
        validateRequest(target, technicianId, resolution);

        return tickets.update(id, current -> {
            current.validateTransition(target);

            if (target == Status.IN_PROGRESS
                    && technicians.findById(technicianId).isEmpty()) {
                throw new WorkshopException(
                        ErrorCode.TECHNICIAN_NOT_FOUND,
                        "Technician not found: " + technicianId
                );
            }

            return current.transition(
                    target,
                    technicianId,
                    resolution
            );
        });
    }

    private void validateRequest(
            Status target,
            Long technicianId,
            String resolution
    ) {
        if (target == null) {
            throw new WorkshopException(
                    ErrorCode.INVALID_REQUEST,
                    "Status is required"
            );
        }

        if (target == Status.IN_PROGRESS
                && technicianId == null) {
            throw new WorkshopException(
                    ErrorCode.INVALID_REQUEST,
                    "Technician is required"
            );
        }

        if (target == Status.READY
                && (resolution == null || resolution.isBlank())) {
            throw new WorkshopException(
                    ErrorCode.INVALID_REQUEST,
                    "Resolution is required"
            );
        }
    }
}
