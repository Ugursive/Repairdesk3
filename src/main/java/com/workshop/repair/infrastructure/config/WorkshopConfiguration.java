
package com.workshop.repair.infrastructure.config;

import com.workshop.repair.application.ReportService;
import com.workshop.repair.application.TechnicianRepository;
import com.workshop.repair.application.TicketRepository;
import com.workshop.repair.application.TicketService;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties({
        SlaProperties.class,
        ReportProperties.class
})
public class WorkshopConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public TicketService ticketService(
            TicketRepository tickets,
            TechnicianRepository technicians,
            Clock clock,
            SlaProperties properties
    ) {
        return new TicketService(
                tickets,
                technicians,
                clock,
                properties.normal(),
                properties.urgent()
        );
    }

    @Bean
    public ReportService reportService(
            TicketRepository tickets,
            Clock clock
    ) {
        return new ReportService(tickets, clock);
    }
}
