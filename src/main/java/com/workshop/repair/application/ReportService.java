package com.workshop.repair.application;

import com.workshop.repair.domain.Status;
import com.workshop.repair.domain.Ticket;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ReportService {

    private final TicketRepository tickets;
    private final Clock clock;

    public ReportService(
            TicketRepository tickets,
            Clock clock
    ) {
        this.tickets = tickets;
        this.clock = clock;
    }

    public WorkloadReport getWorkload() {
        List<Ticket> allTickets = tickets.findAll();
        Instant now = clock.instant();

        Map<Status, Long> counts = allTickets.stream()
                .collect(Collectors.groupingBy(
                        Ticket::status,
                        Collectors.counting()
                ));

        Map<Status, Long> byStatus =
                Arrays.stream(Status.values())
                        .collect(Collectors.toMap(
                                Function.identity(),
                                status -> counts.getOrDefault(
                                        status, 0L
                                ),
                                Long::sum,
                                () -> new EnumMap<>(Status.class)
                        ));

        long overdueCount = allTickets.stream()
                .filter(ticket -> ticket.isOverdue(now))
                .count();

        return new WorkloadReport(
                byStatus,
                overdueCount
        );
    }
}
