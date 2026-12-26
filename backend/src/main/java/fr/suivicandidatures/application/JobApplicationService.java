package fr.suivicandidatures.application;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class JobApplicationService {

    private final JobApplicationRepository repository;
    private final ApplicationHistory history;
    private final ExcelExporter excelExporter;
    private final Clock clock;

    public JobApplicationService(JobApplicationRepository repository, ApplicationHistory history,
            ExcelExporter excelExporter, Clock clock) {
        this.repository = repository;
        this.history = history;
        this.excelExporter = excelExporter;
        this.clock = clock;
    }

    public List<JobApplicationResponse> search(Long userId, ApplicationStatus status, String text,
            boolean onlyFollowUpDue) {
        Collection<ApplicationStatus> statuses =
                status == null ? EnumSet.allOf(ApplicationStatus.class) : EnumSet.of(status);
        LocalDate today = LocalDate.now(clock);
        TextSearch textSearch = new TextSearch(text);
        return repository.findByUserIdAndStatusInOrderByUpdatedAtDescIdDesc(userId, statuses).stream()
                .filter(textSearch::matches)
                .map(application -> JobApplicationResponse.from(application, today))
                .filter(application -> !onlyFollowUpDue || application.followUpDue())
                .toList();
    }

    public JobApplicationResponse get(Long userId, Long id) {
        return toResponse(find(userId, id));
    }

    public List<HistoryEntry> history(Long userId, Long id) {
        return history.read(find(userId, id).getId());
    }

    public SummaryResponse summary(Long userId) {
        Map<ApplicationStatus, Long> byStatus = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status, 0L);
        }
        repository.countByStatus(userId).forEach(count -> byStatus.put(count.getStatus(), count.getTotal()));

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long followUpsDue = repository.countByUserIdAndStatusInAndFollowUpOnLessThanEqual(
                userId, FollowUpRule.WAITING_FOR_ANSWER, LocalDate.now(clock));
        return new SummaryResponse(total, followUpsDue, byStatus);
    }

    /** Classeur Excel des candidatures envoyées entre deux dates, incluses. */
    public byte[] export(Long userId, LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new InvalidPeriodException();
        }
        List<JobApplication> applications =
                repository.findByUserIdAndStatusNotAndAppliedOnBetweenOrderByAppliedOnAscIdAsc(
                        userId, ApplicationStatus.TO_SEND, from, to);
        if (applications.isEmpty()) {
            throw new NothingToExportException();
        }
        return excelExporter.export(applications);
    }

    @Transactional
    public JobApplicationResponse create(Long userId, JobApplicationRequest request, ChangeOrigin origin) {
        Instant now = clock.instant();
        JobApplicationResponse created = toResponse(repository.save(new JobApplication(userId, request, now)));
        history.recordCreation(created, origin, now);
        return created;
    }

    @Transactional
    public JobApplicationResponse update(Long userId, Long id, JobApplicationRequest request,
            ChangeOrigin origin) {
        JobApplication application = find(userId, id);
        JobApplicationResponse before = toResponse(application);
        Instant now = clock.instant();
        // L'entité est suivie par Hibernate : la modification est écrite en fin de transaction.
        application.update(request, now);
        JobApplicationResponse after = toResponse(application);
        history.recordUpdate(before, after, origin, now);
        return after;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        repository.delete(find(userId, id));
    }

    private JobApplication find(Long userId, Long id) {
        return repository.findByIdAndUserId(id, userId).orElseThrow(ApplicationNotFoundException::new);
    }

    private JobApplicationResponse toResponse(JobApplication application) {
        return JobApplicationResponse.from(application, LocalDate.now(clock));
    }
}
