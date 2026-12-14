package com.workshop.repair.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "repair.sla")
public record SlaProperties(
        Duration normal,
        Duration urgent
) {

    public SlaProperties {
        if (normal == null || urgent == null) {
            throw new IllegalArgumentException(
                    "Both SLA durations are required"
            );
        }

        if (normal.isZero() || normal.isNegative()
                || urgent.isZero() || urgent.isNegative()) {
            throw new IllegalArgumentException(
                    "SLA durations must be positive"
            );
        }

        if (urgent.compareTo(normal) >= 0) {
            throw new IllegalArgumentException(
                    "Urgent SLA must be shorter than normal SLA"
            );
        }
    }
}
