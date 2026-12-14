
package com.workshop.repair;

import com.workshop.repair.infrastructure.web.TicketResponse;
import com.workshop.repair.application.WorkloadReport;
import com.workshop.repair.domain.Status;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "repair.sla.urgent=4h"
)
class WorkshopIntegrationTest {

    @LocalServerPort
    private int port;

    private RestClient client() {
        return RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    private TicketResponse create(String priority) {
        return client().post()
                .uri("/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "deviceName": "Laptop",
                          "issueDescription": "Broken screen",
                          "priority": "%s"
                        }
                        """.formatted(priority))
                .retrieve()
                .body(TicketResponse.class);
    }

    private TicketResponse changeStatus(
            long id,
            String body
    ) {
        return client().patch()
                .uri("/tickets/" + id + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(TicketResponse.class);
    }

    @Test
    void completesFullLifecycleThroughHttp() {
        TicketResponse created = create("NORMAL");

        assertNotNull(created);
        assertEquals(Status.RECEIVED, created.status());

        TicketResponse assigned = changeStatus(
                created.id(),
                """
                {
                  "status": "IN_PROGRESS",
                  "technicianId": 1
                }
                """
        );

        assertNotNull(assigned);
        assertEquals(Status.IN_PROGRESS, assigned.status());
        assertEquals(Long.valueOf(1L), assigned.technicianId());

        TicketResponse ready = changeStatus(
                created.id(),
                """
                {
                  "status": "READY",
                  "resolution": "Screen replaced"
                }
                """
        );

        assertNotNull(ready);
        assertEquals(Status.READY, ready.status());
        assertEquals("Screen replaced", ready.resolution());

        TicketResponse issued = changeStatus(
                created.id(),
                """
                {
                  "status": "ISSUED"
                }
                """
        );

        assertNotNull(issued);
        assertEquals(Status.ISSUED, issued.status());

        TicketResponse saved = client().get()
                .uri("/tickets/" + created.id())
                .retrieve()
                .body(TicketResponse.class);

        assertEquals(issued, saved);
        assertEquals(created.deadline(), saved.deadline());
        assertEquals(Long.valueOf(1L), saved.technicianId());
    }

    @Test
    void overridesUrgentSlaWithoutChangingNormalSla() {
        TicketResponse urgent = create("URGENT");
        TicketResponse normal = create("NORMAL");

        assertNotNull(urgent);
        assertNotNull(normal);

        assertEquals(
                Duration.ofHours(4),
                Duration.between(
                        urgent.receivedAt(),
                        urgent.deadline()
                )
        );

        assertEquals(
                Duration.ofHours(48),
                Duration.between(
                        normal.receivedAt(),
                        normal.deadline()
                )
        );
    }

    @Test
    void workloadContainsEveryStatus() {
        WorkloadReport report = client().get()
                .uri("/reports/workload")
                .retrieve()
                .body(WorkloadReport.class);

        assertNotNull(report);

        for (Status status : Status.values()) {
            assertTrue(report.byStatus().containsKey(status));
        }

        assertTrue(report.overdueCount() >= 0);
    }
}
