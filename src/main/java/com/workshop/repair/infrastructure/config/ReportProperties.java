
package com.workshop.repair.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "repair.reports")
public record ReportProperties(
        Path directory
) {

    public ReportProperties {
        if (directory == null) {
            throw new IllegalArgumentException(
                    "Report directory is required"
            );
        }
    }
}
