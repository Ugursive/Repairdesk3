
package com.workshop.repair.application;

import com.workshop.repair.domain.*;
import com.workshop.repair.infrastructure.persistence.InMemoryTicketRepository;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    private final Instant now =
            Instant.parse("2026-01-01T10:00:00Z");

    private final TicketRepository tickets =
            new InMemoryTicketRepository();

    private final ReportService service =
            new ReportService(
                    tickets,
                    Clock.fixed(now, ZoneOffset.UTC)
            );

    @Test
    void emptyReportContainsAllStatuses() {
        WorkloadReport report = service.getWorkload();

        assertEquals(
                Map.of(
                        Status.RECEIVED, 0L,
                        Status.IN_PROGRESS, 0L,
                        Status.READY, 0L,
                        Status.ISSUED, 0L
                ),
                report.byStatus()
        );

        assertEquals(0L, report.overdueCount());
    }

    @Test
    void countsStatusesAndOverdueTickets() {
        Ticket overdue = Ticket.receive(
                tickets.nextId(),
                "Laptop",
                "Issue",
                Priority.URGENT,
                now.minus(Duration.ofHours(10)),
                Duration.ofHours(48),
                Duration.ofHours(8)
        );

        Ticket normal = Ticket.receive(
                tickets.nextId(),
                "Phone",
                "Issue",
                Priority.NORMAL,
                now,
                Duration.ofHours(48),
                Duration.ofHours(8)
        );

        Ticket ready = Ticket.receive(
                tickets.nextId(),
                "Tablet",
                "Issue",
                Priority.URGENT,
                now.minus(Duration.ofHours(10)),
                Duration.ofHours(48),
                Duration.ofHours(8)
        ).transition(
                Status.IN_PROGRESS,
                1L,
                null
        ).transition(
                Status.READY,
                null,
                "Repaired"
        );

        tickets.save(overdue);
        tickets.save(normal);
        tickets.save(ready);

        WorkloadReport report = service.getWorkload();

        assertEquals(
                Map.of(
                        Status.RECEIVED, 2L,
                        Status.IN_PROGRESS, 0L,
                        Status.READY, 1L,
                        Status.ISSUED, 0L
                ),
                report.byStatus()
        );

        assertEquals(1L, report.overdueCount());
    }
}
