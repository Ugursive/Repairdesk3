package com.workshop.repair.domain;

import java.time.Duration;
import java.time.Instant;

public record Ticket(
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

    public static Ticket receive(
            long id,
            String deviceName,
            String issueDescription,
            Priority priority,
            Instant receivedAt,
            Duration normalSla,
            Duration urgentSla
    ) {
        requireText(deviceName);
        requireText(issueDescription);

        Priority actualPriority =
                priority == null ? Priority.NORMAL : priority;

        Duration sla = actualPriority == Priority.URGENT
                ? urgentSla
                : normalSla;

        return new Ticket(
                id,
                deviceName,
                issueDescription,
                actualPriority,
                Status.RECEIVED,
                receivedAt,
                receivedAt.plus(sla),
                null,
                null
        );
    }

    public void validateTransition(Status target) {
        boolean allowed = switch (status) {
            case RECEIVED -> target == Status.IN_PROGRESS;
            case IN_PROGRESS -> target == Status.READY;
            case READY -> target == Status.ISSUED;
            case ISSUED -> false;
        };

        if (!allowed) {
            throw new WorkshopException(
                    ErrorCode.INVALID_TRANSITION,
                    "Invalid status transition"
            );
        }
    }

    public Ticket transition(
            Status target,
            Long newTechnicianId,
            String newResolution
    ) {
        validateTransition(target);

        if (target == Status.IN_PROGRESS
                && newTechnicianId == null) {
            throw new WorkshopException(
                    ErrorCode.INVALID_REQUEST,
                    "Technician is required"
            );
        }

        if (target == Status.READY) {
            requireText(newResolution);
        }

        return new Ticket(
                id,
                deviceName,
                issueDescription,
                priority,
                target,
                receivedAt,
                deadline,
                target == Status.IN_PROGRESS
                        ? newTechnicianId : technicianId,
                target == Status.READY
                        ? newResolution : resolution
        );
    }

    public boolean isOverdue(Instant now) {
        return (status == Status.RECEIVED
                || status == Status.IN_PROGRESS)
                && now.isAfter(deadline);
    }

    private static void requireText(String value) {
        if (value == null || value.isBlank()) {
            throw new WorkshopException(
                    ErrorCode.INVALID_REQUEST,
                    "Required text must not be blank"
            );
        }
    }
}
