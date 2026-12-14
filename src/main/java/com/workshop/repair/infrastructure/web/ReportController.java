package com.workshop.repair.infrastructure.web;

import com.workshop.repair.application.ReportService;
import com.workshop.repair.application.WorkloadReport;
import com.workshop.repair.infrastructure.files.CsvReportExporter;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService service;
    private final CsvReportExporter exporter;

    public ReportController(
            ReportService service,
            CsvReportExporter exporter
    ) {
        this.service = service;
        this.exporter = exporter;
    }

    @GetMapping("/workload")
    public WorkloadReport getWorkload() {
        return service.getWorkload();
    }

    @PostMapping("/workload/export")
    public Map<String, String> exportWorkload() {
        Path file = exporter.export();

        return Map.of(
                "file", file.toString(),
                "status", "EXPORTED"
        );
    }
}
