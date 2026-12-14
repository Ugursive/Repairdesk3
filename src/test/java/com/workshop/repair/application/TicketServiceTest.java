package com.workshop.repair.application;

import com.workshop.repair.domain.*;
import com.workshop.repair.infrastructure.persistence.InMemoryTicketRepository;
import com.workshop.repair.infrastructure.persistence.InMemoryTechnicianRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TicketServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-01-01T10:00:00Z");

    private TicketService service;

    @BeforeEach
    void setUp() {
        TicketRepository tickets =
                new InMemoryTicketRepository();

        TechnicianRepository technicians =
                new InMemoryTechnicianRepository();

        technicians.save(new Technician(1L, "Alex"));
        technicians.save(new Technician(2L, "Max"));

        service = new TicketService(
                tickets,
                technicians,
                Clock.fixed(NOW, ZoneOffset.UTC),
                Duration.ofHours(48),
                Duration.ofHours(8)
        );
    }

    @Test
    void createsNormalTicketWithCorrectDeadline() {
        Ticket ticket = service.create(
                "Laptop",
                "Broken screen",
                null
        );

        assertEquals(Priority.NORMAL, ticket.priority());
        assertEquals(Status.RECEIVED, ticket.status());
        assertEquals(NOW, ticket.receivedAt());
        assertEquals(
                NOW.plus(Duration.ofHours(48)),
                ticket.deadline()
        );
    }

    @Test
    void createsUrgentTicketWithCorrectDeadline() {
        Ticket ticket = service.create(
                "Phone",
                "Does not charge",
                Priority.URGENT
        );

        assertEquals(Priority.URGENT, ticket.priority());
        assertEquals(
                NOW.plus(Duration.ofHours(8)),
                ticket.deadline()
        );
    }

    @Test
    void completesFullTicketLifecycle() {
        Ticket created = service.create(
                "Laptop",
                "Broken screen",
                Priority.NORMAL
        );

        Ticket assigned = service.changeStatus(
                created.id(),
                Status.IN_PROGRESS,
                1L,
                null
        );

        assertEquals(Status.IN_PROGRESS, assigned.status());
        assertEquals(Long.valueOf(1L), assigned.technicianId());

        Ticket ready = service.changeStatus(
                created.id(),
                Status.READY,
                null,
                "Screen replaced"
        );

        assertEquals(Status.READY, ready.status());
        assertEquals("Screen replaced", ready.resolution());
        assertEquals(Long.valueOf(1L), ready.technicianId());

        Ticket issued = service.changeStatus(
                created.id(),
                Status.ISSUED,
                null,
                null
        );

        assertEquals(Status.ISSUED, issued.status());
        assertEquals(Long.valueOf(1L), issued.technicianId());
        assertEquals("Screen replaced", issued.resolution());
        assertEquals(created.deadline(), issued.deadline());
        assertEquals(issued, service.get(created.id()));
    }

    @Test
    void rejectsInvalidTransition() {
        Ticket ticket = service.create(
                "Tablet",
                "Broken battery",
                Priority.NORMAL
        );

        WorkshopException exception = assertThrows(
                WorkshopException.class,
                () -> service.changeStatus(
                        ticket.id(),
                        Status.ISSUED,
                        null,
                        null
                )
        );

        assertEquals(
                ErrorCode.INVALID_TRANSITION,
                exception.getCode()
        );

        assertEquals(
                Status.RECEIVED,
                service.get(ticket.id()).status()
        );
    }

    @Test
    void rejectsUnknownTechnician() {
        Ticket ticket = service.create(
                "Phone",
                "Broken screen",
                Priority.NORMAL
        );

        WorkshopException exception = assertThrows(
                WorkshopException.class,
                () -> service.changeStatus(
                        ticket.id(),
                        Status.IN_PROGRESS,
                        999L,
                        null
                )
        );

        assertEquals(
                ErrorCode.TECHNICIAN_NOT_FOUND,
                exception.getCode()
        );
    }

    @Test
    void combinesFiltersAndSortsTickets() {
        Ticket normal = service.create(
                "Laptop",
                "Issue",
                Priority.NORMAL
        );

        Ticket urgentFirst = service.create(
                "Phone",
                "Issue",
                Priority.URGENT
        );

        Ticket urgentSecond = service.create(
                "Tablet",
                "Issue",
                Priority.URGENT
        );

        Ticket assigned = service.create(
                "Monitor",
                "Issue",
                Priority.URGENT
        );

        service.changeStatus(
                assigned.id(),
                Status.IN_PROGRESS,
                1L,
                null
        );

        List<Ticket> filtered = service.findAll(
                Status.RECEIVED,
                Priority.URGENT
        );

        assertEquals(
                List.of(urgentFirst, urgentSecond),
                filtered
        );

        List<Ticket> received = service.findAll(
                Status.RECEIVED,
                null
        );

        assertEquals(
                List.of(urgentFirst, urgentSecond, normal),
                received
        );
    }

    @Test
    void validatesRequestBeforeTicketLookup() {
        WorkshopException exception = assertThrows(
                WorkshopException.class,
                () -> service.changeStatus(
                        999L,
                        Status.READY,
                        null,
                        " "
                )
        );

        assertEquals(
                ErrorCode.INVALID_REQUEST,
                exception.getCode()
        );
    }

    @Test
    void checksTransitionBeforeTechnicianLookup() {
        Ticket ticket = service.create(
                "Laptop",
                "Issue",
                Priority.NORMAL
        );

        service.changeStatus(
                ticket.id(),
                Status.IN_PROGRESS,
                1L,
                null
        );

        WorkshopException exception = assertThrows(
                WorkshopException.class,
                () -> service.changeStatus(
                        ticket.id(),
                        Status.IN_PROGRESS,
                        999L,
                        null
                )
        );

        assertEquals(
                ErrorCode.INVALID_TRANSITION,
                exception.getCode()
        );
    }
}
