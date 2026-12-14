
package com.workshop.repair.infrastructure.config;

import com.workshop.repair.application.TechnicianRepository;
import com.workshop.repair.application.TicketService;
import com.workshop.repair.domain.Priority;
import com.workshop.repair.domain.Status;
import com.workshop.repair.domain.Technician;
import com.workshop.repair.domain.Ticket;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DemoDataInitializer implements CommandLineRunner {

    private final TechnicianRepository technicians;
    private final TicketService tickets;

    public DemoDataInitializer(
            TechnicianRepository technicians,
            TicketService tickets
    ) {
        this.technicians = technicians;
        this.tickets = tickets;
    }

    @Override
    public void run(String... args) {
        technicians.save(new Technician(1L, "Alex"));
        technicians.save(new Technician(2L, "Max"));

        tickets.create(
                "Laptop",
                "Does not turn on",
                Priority.NORMAL
        );

        Ticket phone = tickets.create(
                "Smartphone",
                "Broken display",
                Priority.URGENT
        );

        tickets.changeStatus(
                phone.id(),
                Status.IN_PROGRESS,
                1L,
                null
        );

        Ticket tablet = tickets.create(
                "Tablet",
                "Battery drains quickly",
                Priority.NORMAL
        );

        tickets.changeStatus(
                tablet.id(),
                Status.IN_PROGRESS,
                2L,
                null
        );

        tickets.changeStatus(
                tablet.id(),
                Status.READY,
                null,
                "Battery replaced"
        );
    }
}
