
package com.workshop.repair.infrastructure.web;

import com.workshop.repair.domain.Priority;
import com.workshop.repair.domain.Status;

import java.time.Instant;

public record TicketResponse(
        long id,
        String deviceName,
        String issueDescription,
        Priority priority,
        Status status,
        Instant receivedAt,
        Instant deadline,
        Long technicianId,
        String resolution
) {
}
