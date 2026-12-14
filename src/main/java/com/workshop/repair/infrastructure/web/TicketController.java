package com.workshop.repair.infrastructure.web;

import com.workshop.repair.application.TicketService;
import com.workshop.repair.domain.Priority;
import com.workshop.repair.domain.Status;
import com.workshop.repair.domain.Ticket;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/tickets")
public class TicketController {

    private final TicketService service;
    private final TicketMapper mapper;

    public TicketController(
            TicketService service,
            TicketMapper mapper
    ) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(
            @Valid @RequestBody CreateTicketRequest request
    ) {
        Ticket ticket = service.create(
                request.deviceName(),
                request.issueDescription(),
                request.priority()
        );

        return ResponseEntity
                .created(URI.create("/tickets/" + ticket.id()))
                .body(mapper.toResponse(ticket));
    }

    @GetMapping("/{id}")
    public TicketResponse get(
            @PathVariable("id") long id
    ) {
        return mapper.toResponse(service.get(id));
    }

    @GetMapping
    public List<TicketResponse> findAll(
            @RequestParam(name = "status", required = false)
            Status status,
            @RequestParam(name = "priority", required = false)
            Priority priority
    ) {
        return service.findAll(status, priority)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @PatchMapping("/{id}/status")
    public TicketResponse changeStatus(
            @PathVariable("id") long id,
            @Valid @RequestBody ChangeStatusRequest request
    ) {
        Ticket ticket = service.changeStatus(
                id,
                request.status(),
                request.technicianId(),
                request.resolution()
        );

        return mapper.toResponse(ticket);
    }
}
