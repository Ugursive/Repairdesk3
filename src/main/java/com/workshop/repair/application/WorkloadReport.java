package com.workshop.repair.application;

import com.workshop.repair.domain.Status;

import java.util.Map;

public record WorkloadReport(
        Map<Status, Long> byStatus,
        long overdueCount
) {
}
