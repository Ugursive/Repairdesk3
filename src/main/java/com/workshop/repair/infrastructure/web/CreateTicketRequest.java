
package com.workshop.repair.infrastructure.web;

import com.workshop.repair.domain.Priority;
import jakarta.validation.constraints.NotBlank;

public record CreateTicketRequest(
        @NotBlank String deviceName,
        @NotBlank String issueDescription,
        Priority priority
) {
}
