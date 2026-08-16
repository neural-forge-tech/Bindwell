package com.bindwell.job;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record Job(
        String id,
        String title,
        String clientName,
        String bindingStyle,
        String paperType,
        int pageCount,
        LocalDate dueOn,
        JobStatus status,
        String notes,
        List<String> tags,
        Instant createdAt,
        Instant updatedAt
) {
}
