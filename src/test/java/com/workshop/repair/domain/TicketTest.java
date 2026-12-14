package com.workshop.repair.domain;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class TicketTest {

    private final Instant now =
            Instant.parse("2026-01-01T10:00:00Z");

    private Ticket createTicket() {
        return Ticket.receive(
                1L,
                "Laptop",
                "Broken screen",
                Priority.URGENT,
                now,
                Duration.ofHours(48),
                Duration.ofHours(8)
        );
    }

    @Test
    void isNotOverdueExactlyAtDeadline() {
        Ticket ticket = createTicket();

        Clock clock = Clock.fixed(
                ticket.deadline(),
                ZoneOffset.UTC
        );

        assertFalse(ticket.isOverdue(clock.instant()));
    }

    @Test
    void isOverdueAfterDeadline() {
        Ticket ticket = createTicket();

        Clock clock = Clock.fixed(
                ticket.deadline().plusNanos(1),
                ZoneOffset.UTC
        );

        assertTrue(ticket.isOverdue(clock.instant()));
    }

    @Test
    void inProgressTicketCanBeOverdue() {
        Ticket ticket = createTicket().transition(
                Status.IN_PROGRESS,
                1L,
                null
        );

        assertTrue(
                ticket.isOverdue(
                        ticket.deadline().plusSeconds(1)
                )
        );
    }

    @Test
    void readyTicketIsNotOverdue() {
        Ticket ticket = createTicket()
                .transition(Status.IN_PROGRESS, 1L, null)
                .transition(Status.READY, null, "Repaired");

        assertFalse(
                ticket.isOverdue(
                        ticket.deadline().plusSeconds(1)
                )
        );
    }

    @Test
    void issuedTicketIsNotOverdue() {
        Ticket ticket = createTicket()
                .transition(Status.IN_PROGRESS, 1L, null)
                .transition(Status.READY, null, "Repaired")
                .transition(Status.ISSUED, null, null);

        assertFalse(
                ticket.isOverdue(
                        ticket.deadline().plusSeconds(1)
                )
        );
    }
}
