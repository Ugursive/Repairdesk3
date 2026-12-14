
package com.workshop.repair.infrastructure.web;

import com.workshop.repair.application.TicketService;
import com.workshop.repair.domain.*;
import com.workshop.repair.infrastructure.persistence.InMemoryTicketRepository;
import com.workshop.repair.infrastructure.persistence.InMemoryTechnicianRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TicketControllerTest {

    private MockMvc mvc;
    private TicketService service;

    @BeforeEach
    void setUp() {
        var tickets = new InMemoryTicketRepository();
        var technicians = new InMemoryTechnicianRepository();

        technicians.save(new Technician(1L, "Alex"));
        technicians.save(new Technician(2L, "Max"));

        service = new TicketService(
                tickets,
                technicians,
                Clock.fixed(
                        Instant.parse("2026-01-01T10:00:00Z"),
                        ZoneOffset.UTC
                ),
                Duration.ofHours(48),
                Duration.ofHours(8)
        );

        mvc = MockMvcBuilders
                .standaloneSetup(
                        new TicketController(
                                service,
                                new TicketMapper()
                        )
                )
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .build();
    }

    private Ticket createTicket() {
        return service.create(
                "Laptop",
                "Broken screen",
                Priority.NORMAL
        );
    }

    @Test
    void createsTicketAndReturnsLocation() throws Exception {
        mvc.perform(post("/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "deviceName": "Laptop",
                          "issueDescription": "Broken screen"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "/tickets/1"
                ))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.priority").value("NORMAL"))
                .andExpect(jsonPath("$.status").value("RECEIVED"));
    }

    @Test
    void getsTicketById() throws Exception {
        Ticket ticket = createTicket();

        mvc.perform(get("/tickets/" + ticket.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.id()))
                .andExpect(jsonPath("$.deviceName").value("Laptop"))
                .andExpect(jsonPath("$.deadline").exists());
    }

    @Test
    void assignsTechnician() throws Exception {
        Ticket ticket = createTicket();

        mvc.perform(patch(
                "/tickets/" + ticket.id() + "/status"
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "status": "IN_PROGRESS",
                          "technicianId": 1
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("IN_PROGRESS"))
                .andExpect(jsonPath("$.technicianId").value(1));
    }

    @Test
    void rejectsBlankDeviceName() throws Exception {
        mvc.perform(post("/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "deviceName": " ",
                          "issueDescription": "Broken screen"
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void rejectsMissingIssueDescription() throws Exception {
        mvc.perform(post("/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "deviceName": "Laptop"
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void rejectsUnknownPriority() throws Exception {
        mvc.perform(post("/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "deviceName": "Laptop",
                          "issueDescription": "Broken screen",
                          "priority": "HIGH"
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void returnsNotFoundForUnknownTicket() throws Exception {
        mvc.perform(get("/tickets/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("TICKET_NOT_FOUND"));
    }

    @Test
    void returnsNotFoundForUnknownTechnician() throws Exception {
        Ticket ticket = createTicket();

        mvc.perform(patch(
                "/tickets/" + ticket.id() + "/status"
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "status": "IN_PROGRESS",
                          "technicianId": 999
                        }
                        """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("TECHNICIAN_NOT_FOUND"));
    }

    @Test
    void rejectsInvalidTransition() throws Exception {
        Ticket ticket = createTicket();

        mvc.perform(patch(
                "/tickets/" + ticket.id() + "/status"
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "status": "ISSUED"
                        }
                        """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_TRANSITION"));
    }

    @Test
    void rejectsMissingTechnicianId() throws Exception {
        Ticket ticket = createTicket();

        mvc.perform(patch(
                "/tickets/" + ticket.id() + "/status"
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "status": "IN_PROGRESS"
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void combinesStatusAndPriorityFilters() throws Exception {
        createTicket();

        Ticket urgent = service.create(
                "Phone",
                "Broken display",
                Priority.URGENT
        );

        mvc.perform(get("/tickets")
                .param("status", "RECEIVED")
                .param("priority", "URGENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(urgent.id()))
                .andExpect(jsonPath("$[0].priority")
                        .value("URGENT"));
    }
}
