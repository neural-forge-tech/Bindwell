package com.bindwell.job;

import com.bindwell.error.BadRequestException;
import com.bindwell.error.NotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class JobService {

    private static final Set<String> BINDING_STYLES = Set.of(
            "case", "coptic", "longstitch", "limp", "fine"
    );

    private final Map<String, Job> jobs = new ConcurrentHashMap<>();

    public JobService() {
        seed();
    }

    public Job create(CreateJobRequest request) {
        String style = normalizeBindingStyle(request.bindingStyle());
        Instant now = Instant.now();
        Job job = new Job(
                UUID.randomUUID().toString(),
                request.title().trim(),
                request.clientName().trim(),
                style,
                request.paperType().trim().toLowerCase(Locale.ROOT),
                request.pageCount(),
                request.dueOn(),
                request.status() == null ? JobStatus.QUOTED : request.status(),
                normalizeNotes(request.notes()),
                normalizeTags(request.tags()),
                now,
                now
        );
        jobs.put(job.id(), job);
        return job;
    }

    public Job get(String id) {
        return Optional.ofNullable(jobs.get(id))
                .orElseThrow(() -> new NotFoundException("Job " + id + " not found"));
    }

    public JobListResponse list(
            JobStatus status,
            String bindingStyle,
            String tag,
            String q,
            int limit,
            int offset
    ) {
        int safeLimit = Math.clamp(limit, 1, 100);
        int safeOffset = Math.max(offset, 0);

        String styleFilter = bindingStyle == null || bindingStyle.isBlank()
                ? null
                : bindingStyle.trim().toLowerCase(Locale.ROOT);

        List<Job> filtered = jobs.values().stream()
                .filter(j -> status == null || j.status() == status)
                .filter(j -> styleFilter == null || j.bindingStyle().equals(styleFilter))
                .filter(j -> tag == null || tag.isBlank()
                        || j.tags().contains(tag.trim().toLowerCase(Locale.ROOT)))
                .filter(j -> q == null || q.isBlank() || matchesQuery(j, q.trim()))
                .sorted(Comparator.comparing(Job::dueOn)
                        .thenComparing(Job::title, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<Job> page = filtered.stream()
                .skip(safeOffset)
                .limit(safeLimit)
                .toList();

        return new JobListResponse(page, filtered.size(), safeLimit, safeOffset);
    }

    public Job update(String id, UpdateJobRequest request) {
        Job existing = get(id);

        if (request.title() != null && request.title().isBlank()) {
            throw new BadRequestException("title must not be blank");
        }
        if (request.clientName() != null && request.clientName().isBlank()) {
            throw new BadRequestException("clientName must not be blank");
        }
        if (request.bindingStyle() != null && request.bindingStyle().isBlank()) {
            throw new BadRequestException("bindingStyle must not be blank");
        }
        if (request.paperType() != null && request.paperType().isBlank()) {
            throw new BadRequestException("paperType must not be blank");
        }

        Job updated = new Job(
                existing.id(),
                request.title() != null ? request.title().trim() : existing.title(),
                request.clientName() != null ? request.clientName().trim() : existing.clientName(),
                request.bindingStyle() != null
                        ? normalizeBindingStyle(request.bindingStyle())
                        : existing.bindingStyle(),
                request.paperType() != null
                        ? request.paperType().trim().toLowerCase(Locale.ROOT)
                        : existing.paperType(),
                request.pageCount() != null ? request.pageCount() : existing.pageCount(),
                request.dueOn() != null ? request.dueOn() : existing.dueOn(),
                request.status() != null ? request.status() : existing.status(),
                request.notes() != null ? normalizeNotes(request.notes()) : existing.notes(),
                request.tags() != null ? normalizeTags(request.tags()) : existing.tags(),
                existing.createdAt(),
                Instant.now()
        );
        jobs.put(id, updated);
        return updated;
    }

    public Job startSewing(String id) {
        Job existing = get(id);
        if (existing.status() != JobStatus.QUOTED) {
            throw new BadRequestException("Only quoted jobs can move to sewing");
        }
        return update(id, new UpdateJobRequest(
                null, null, null, null, null, null,
                JobStatus.SEWING,
                null, null
        ));
    }

    public Job startCovering(String id) {
        Job existing = get(id);
        if (existing.status() != JobStatus.SEWING) {
            throw new BadRequestException("Sew the text block before covering");
        }
        return update(id, new UpdateJobRequest(
                null, null, null, null, null, null,
                JobStatus.COVERING,
                null, null
        ));
    }

    public Job startFinishing(String id) {
        Job existing = get(id);
        if (existing.status() != JobStatus.COVERING) {
            throw new BadRequestException("Cover the book before finishing");
        }
        return update(id, new UpdateJobRequest(
                null, null, null, null, null, null,
                JobStatus.FINISHING,
                null, null
        ));
    }

    public Job deliver(String id) {
        Job existing = get(id);
        if (existing.status() != JobStatus.FINISHING) {
            throw new BadRequestException("Only finishing jobs can be delivered");
        }
        return update(id, new UpdateJobRequest(
                null, null, null, null, null, null,
                JobStatus.DELIVERED,
                null, null
        ));
    }

    public void delete(String id) {
        if (jobs.remove(id) == null) {
            throw new NotFoundException("Job " + id + " not found");
        }
    }

    void clear() {
        jobs.clear();
    }

    private String normalizeBindingStyle(String bindingStyle) {
        String style = bindingStyle.trim().toLowerCase(Locale.ROOT);
        if (!BINDING_STYLES.contains(style)) {
            throw new BadRequestException(
                    "bindingStyle must be one of: case, coptic, longstitch, limp, fine");
        }
        return style;
    }

    private boolean matchesQuery(Job job, String query) {
        String needle = query.toLowerCase(Locale.ROOT);
        return job.title().toLowerCase(Locale.ROOT).contains(needle)
                || job.clientName().toLowerCase(Locale.ROOT).contains(needle)
                || job.bindingStyle().toLowerCase(Locale.ROOT).contains(needle)
                || job.paperType().toLowerCase(Locale.ROOT).contains(needle)
                || job.notes().toLowerCase(Locale.ROOT).contains(needle);
    }

    private String normalizeNotes(String notes) {
        return notes == null ? "" : notes.trim();
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> cleaned = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag == null) {
                continue;
            }
            String value = tag.trim().toLowerCase(Locale.ROOT);
            if (!value.isBlank()) {
                cleaned.add(value);
            }
        }
        return List.copyOf(new ArrayList<>(cleaned));
    }

    private void seed() {
        create(new CreateJobRequest(
                "Harbor Journal",
                "Nora Ellis",
                "case",
                "laid cream",
                192,
                LocalDate.of(2026, 8, 20),
                JobStatus.COVERING,
                "Cloth spine; keep corners crisp.",
                List.of("journal", "gift")
        ));
        create(new CreateJobRequest(
                "Wedding Guest Book",
                "Ellis & Co.",
                "fine",
                "mohawk superfine",
                120,
                LocalDate.of(2026, 8, 28),
                JobStatus.QUOTED,
                "Gold foil title on front board.",
                List.of("wedding", "rush")
        ));
        create(new CreateJobRequest(
                "Sketch Coptic",
                "Civic Arts Week",
                "coptic",
                "mixed media",
                64,
                LocalDate.of(2026, 8, 18),
                JobStatus.FINISHING,
                "Exposed spine with linen thread.",
                List.of("event", "sketch")
        ));
    }
}
