package com.bindwell.job;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateJobRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 120) String clientName,
        @NotBlank @Size(max = 40) String bindingStyle,
        @NotBlank @Size(max = 80) String paperType,
        @Min(8) @Max(2000) int pageCount,
        @NotNull LocalDate dueOn,
        JobStatus status,
        @Size(max = 2000) String notes,
        @Size(max = 20) List<@Size(max = 40) String> tags
) {
}
