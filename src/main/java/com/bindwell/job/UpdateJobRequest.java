package com.bindwell.job;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record UpdateJobRequest(
        @Size(max = 160) String title,
        @Size(max = 120) String clientName,
        @Size(max = 40) String bindingStyle,
        @Size(max = 80) String paperType,
        @Min(8) @Max(2000) Integer pageCount,
        LocalDate dueOn,
        JobStatus status,
        @Size(max = 2000) String notes,
        @Size(max = 20) List<@Size(max = 40) String> tags
) {
}
