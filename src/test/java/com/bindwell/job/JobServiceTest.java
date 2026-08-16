package com.bindwell.job;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobServiceTest {

    private JobService service;

    @BeforeEach
    void setUp() {
        service = new JobService();
        service.clear();
    }

    @Test
    void createAndGetJob() {
        Job created = service.create(new CreateJobRequest(
                "Studio Sketchbook",
                "Sam Ortega",
                "longstitch",
                "cartridge",
                96,
                LocalDate.of(2026, 9, 1),
                JobStatus.QUOTED,
                "Soft cover with linen thread.",
                List.of("sketch", "studio")
        ));

        Job fetched = service.get(created.id());
        assertEquals("Studio Sketchbook", fetched.title());
        assertEquals(JobStatus.QUOTED, fetched.status());
        assertEquals("longstitch", fetched.bindingStyle());
        assertEquals(List.of("sketch", "studio"), fetched.tags());
    }

    @Test
    void listFiltersByBindingStyleAndTag() {
        service.create(new CreateJobRequest(
                "Coptic A",
                "Client A",
                "coptic",
                "mixed media",
                48,
                LocalDate.of(2026, 8, 10),
                JobStatus.SEWING,
                null,
                List.of("event")
        ));
        service.create(new CreateJobRequest(
                "Case B",
                "Client B",
                "case",
                "laid cream",
                160,
                LocalDate.of(2026, 8, 11),
                JobStatus.QUOTED,
                null,
                List.of("gift")
        ));

        JobListResponse coptic = service.list(null, "coptic", "event", null, 50, 0);
        assertEquals(1, coptic.total());
        assertEquals("Coptic A", coptic.items().getFirst().title());
    }

    @Test
    void sewCoverFinishThenDeliver() {
        Job quoted = service.create(new CreateJobRequest(
                "Sample Limp",
                "Amina Cole",
                "limp",
                "handmade",
                80,
                LocalDate.of(2026, 8, 15),
                JobStatus.QUOTED,
                null,
                List.of("sample")
        ));

        assertEquals(JobStatus.SEWING, service.startSewing(quoted.id()).status());
        assertEquals(JobStatus.COVERING, service.startCovering(quoted.id()).status());
        assertEquals(JobStatus.FINISHING, service.startFinishing(quoted.id()).status());
        assertEquals(JobStatus.DELIVERED, service.deliver(quoted.id()).status());
    }

    @Test
    void coverRejectsQuoted() {
        Job quoted = service.create(new CreateJobRequest(
                "Too Early",
                "Temp",
                "case",
                "laid cream",
                64,
                LocalDate.of(2026, 8, 16),
                JobStatus.QUOTED,
                null,
                List.of()
        ));

        assertThrows(com.bindwell.error.BadRequestException.class, () -> service.startCovering(quoted.id()));
    }

    @Test
    void deleteRemovesJob() {
        Job created = service.create(new CreateJobRequest(
                "Temp",
                "Temp",
                "case",
                "laid cream",
                64,
                LocalDate.of(2026, 8, 1),
                JobStatus.QUOTED,
                null,
                List.of()
        ));
        service.delete(created.id());
        assertThrows(com.bindwell.error.NotFoundException.class, () -> service.get(created.id()));
    }

    @Test
    void searchMatchesClient() {
        service.create(new CreateJobRequest(
                "Harbor Notes",
                "Harbor Florist",
                "case",
                "mohawk superfine",
                100,
                LocalDate.of(2026, 8, 8),
                JobStatus.QUOTED,
                null,
                List.of("retail")
        ));

        JobListResponse result = service.list(null, null, null, "florist", 10, 0);
        assertEquals(1, result.total());
        assertTrue(result.items().getFirst().clientName().toLowerCase().contains("florist"));
    }
}
