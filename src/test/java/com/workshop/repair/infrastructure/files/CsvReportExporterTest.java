
package com.workshop.repair.infrastructure.files;

import com.workshop.repair.application.ReportService;
import com.workshop.repair.domain.*;
import com.workshop.repair.infrastructure.config.ReportProperties;
import com.workshop.repair.infrastructure.persistence.InMemoryTicketRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvReportExporterTest {

    @TempDir
    Path directory;

    private final Instant now =
            Instant.parse("2026-01-01T10:00:00Z");

    private final InMemoryTicketRepository tickets =
            new InMemoryTicketRepository();

    private final ReportService reports =
            new ReportService(
                    tickets,
                    Clock.fixed(now, ZoneOffset.UTC)
            );

    private CsvReportExporter exporter(
            AtomicFilePublisher publisher
    ) {
        return new CsvReportExporter(
                reports,
                new ReportProperties(directory),
                publisher
        );
    }

    private void addTicket() {
        tickets.save(Ticket.receive(
                tickets.nextId(),
                "Laptop",
                "Broken screen",
                Priority.NORMAL,
                now,
                Duration.ofHours(48),
                Duration.ofHours(8)
        ));
    }

    @Test
    void createsCsvWithHeaderAndAllMetrics()
            throws IOException {

        addTicket();

        Path file = exporter(
                new AtomicFilePublisher()
        ).export();

        assertEquals(
                directory.resolve("workload.csv"),
                file
        );

        assertEquals(
                List.of(
                        "metric,count",
                        "RECEIVED,1",
                        "IN_PROGRESS,0",
                        "READY,0",
                        "ISSUED,0",
                        "OVERDUE,0"
                ),
                Files.readAllLines(
                        file,
                        StandardCharsets.UTF_8
                )
        );
    }

    @Test
    void replacesExistingReport() throws IOException {
        CsvReportExporter exporter =
                exporter(new AtomicFilePublisher());

        Path file = exporter.export();

        String oldContent = Files.readString(file);

        addTicket();

        Path updated = exporter.export();

        assertEquals(file, updated);

        String newContent = Files.readString(updated);

        assertNotEquals(oldContent, newContent);
        assertTrue(newContent.contains("RECEIVED,1"));
    }

    @Test
    void preservesOldReportWhenPublicationFails()
            throws IOException {

        Path file = exporter(
                new AtomicFilePublisher()
        ).export();

        byte[] oldContent = Files.readAllBytes(file);

        addTicket();

        AtomicFilePublisher failingPublisher =
                new AtomicFilePublisher() {
                    @Override
                    public void publish(
                            Path source,
                            Path target
                    ) throws IOException {
                        throw new AtomicMoveNotSupportedException(
                                source.toString(),
                                target.toString(),
                                "Simulated publication failure"
                        );
                    }
                };

        WorkshopException exception = assertThrows(
                WorkshopException.class,
                () -> exporter(failingPublisher).export()
        );

        assertEquals(
                ErrorCode.REPORT_EXPORT_FAILED,
                exception.getCode()
        );

        assertArrayEquals(
                oldContent,
                Files.readAllBytes(file)
        );

        try (var files = Files.list(directory)) {
            assertEquals(
                    List.of(file),
                    files.toList()
            );
        }
    }
}
