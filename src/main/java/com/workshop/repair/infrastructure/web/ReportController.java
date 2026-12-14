package com.workshop.repair.infrastructure.web;

import com.workshop.repair.application.ReportService;
import com.workshop.repair.application.WorkloadReport;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/workload")
    public WorkloadReport getWorkload() {
        return service.getWorkload();
    }
}
