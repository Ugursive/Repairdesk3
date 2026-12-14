package com.workshop.repair.infrastructure.files;

import com.workshop.repair.application.ReportService;
import com.workshop.repair.application.WorkloadReport;
import com.workshop.repair.domain.ErrorCode;
import com.workshop.repair.domain.Status;
import com.workshop.repair.domain.WorkshopException;
import com.workshop.repair.infrastructure.config.ReportProperties;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class CsvReportExporter {

    private final ReportService reports;
    private final ReportProperties properties;
    private final AtomicFilePublisher publisher;

    public CsvReportExporter(
            ReportService reports,
            ReportProperties properties,
            AtomicFilePublisher publisher
    ) {
        this.reports = reports;
        this.properties = properties;
        this.publisher = publisher;
    }

    public Path export() {
        Path directory = properties.directory();
        Path target = directory.resolve("workload.csv");
        Path temporary = null;

        try {
            Files.createDirectories(directory);

            temporary = Files.createTempFile(
                    directory,
                    "workload-",
                    ".tmp"
            );

            WorkloadReport report = reports.getWorkload();

            StringBuilder csv =
                    new StringBuilder("metric,count\n");

            for (Status status : Status.values()) {
                csv.append(status.name())
                        .append(",")
                        .append(report.byStatus()
                                .getOrDefault(status, 0L))
                        .append("\n");
            }

            csv.append("OVERDUE")
                    .append(",")
                    .append(report.overdueCount())
                    .append("\n");

            Files.writeString(
                    temporary,
                    csv.toString(),
                    StandardCharsets.UTF_8
            );

            publisher.publish(temporary, target);

            return target;

        } catch (IOException | SecurityException exception) {
            throw new WorkshopException(
                    ErrorCode.REPORT_EXPORT_FAILED,
                    "CSV export failed: "
                            + exception.getMessage()
            );
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException | SecurityException ignored) {
                }
            }
        }
    }
}
