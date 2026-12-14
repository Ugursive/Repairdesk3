
package com.workshop.repair.application;

import com.workshop.repair.domain.*;
import com.workshop.repair.infrastructure.persistence.InMemoryTicketRepository;
import com.workshop.repair.infrastructure.persistence.InMemoryTechnicianRepository;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrentAssignmentTest {

    private record Result(
            long technicianId,
            boolean success,
            ErrorCode error
    ) {
    }

    @Test
    void onlyOneTechnicianWinsConcurrentAssignment()
            throws Exception {

        var tickets = new InMemoryTicketRepository();
        var technicians = new InMemoryTechnicianRepository();

        technicians.save(new Technician(1L, "Alex"));
        technicians.save(new Technician(2L, "Max"));

        TicketService service = new TicketService(
                tickets,
                technicians,
                Clock.fixed(
                        Instant.parse("2026-01-01T10:00:00Z"),
                        ZoneOffset.UTC
                ),
                Duration.ofHours(48),
                Duration.ofHours(8)
        );

        Ticket ticket = service.create(
                "Laptop",
                "Broken screen",
                Priority.NORMAL
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {
            Future<Result> first = executor.submit(
                    () -> assign(
                            service,
                            ticket.id(),
                            1L,
                            ready,
                            start
                    )
            );

            Future<Result> second = executor.submit(
                    () -> assign(
                            service,
                            ticket.id(),
                            2L,
                            ready,
                            start
                    )
            );

            assertTrue(ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            List<Result> results = List.of(
                    first.get(5, TimeUnit.SECONDS),
                    second.get(5, TimeUnit.SECONDS)
            );

            List<Result> winners = results.stream()
                    .filter(Result::success)
                    .toList();

            List<Result> losers = results.stream()
                    .filter(result -> !result.success())
                    .toList();

            assertEquals(1, winners.size());
            assertEquals(1, losers.size());

            assertEquals(
                    ErrorCode.INVALID_TRANSITION,
                    losers.getFirst().error()
            );

            Ticket saved = service.get(ticket.id());

            assertEquals(Status.IN_PROGRESS, saved.status());

            assertEquals(
                    Long.valueOf(
                            winners.getFirst().technicianId()
                    ),
                    saved.technicianId()
            );

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(
                    5,
                    TimeUnit.SECONDS
            );
        }
    }

    private Result assign(
            TicketService service,
            long ticketId,
            long technicianId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        ready.countDown();

        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start timeout");
        }

        try {
            service.changeStatus(
                    ticketId,
                    Status.IN_PROGRESS,
                    technicianId,
                    null
            );

            return new Result(
                    technicianId,
                    true,
                    null
            );

        } catch (WorkshopException exception) {
            return new Result(
                    technicianId,
                    false,
                    exception.getCode()
            );
        }
    }
}
