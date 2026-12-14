
package com.workshop.repair.infrastructure.web;

import com.workshop.repair.domain.Ticket;

import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    public TicketResponse toResponse(Ticket ticket) {
        return new TicketResponse(
                ticket.id(),
                ticket.deviceName(),
                ticket.issueDescription(),
                ticket.priority(),
                ticket.status(),
                ticket.receivedAt(),
                ticket.deadline(),
                ticket.technicianId(),
                ticket.resolution()
        );
    }
}
