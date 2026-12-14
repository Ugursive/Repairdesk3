
package com.workshop.repair.infrastructure.web;

import com.workshop.repair.domain.Status;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(
        @NotNull Status status,
        Long technicianId,
        String resolution
) {
}
