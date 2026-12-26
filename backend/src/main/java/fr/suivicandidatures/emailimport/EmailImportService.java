package fr.suivicandidatures.emailimport;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import fr.suivicandidatures.application.ApplicationHistory;
import fr.suivicandidatures.application.ChangeOrigin;
import fr.suivicandidatures.application.HistoryEntry.FieldChange;
import fr.suivicandidatures.application.JobApplicationRequest;
import fr.suivicandidatures.application.JobApplicationResponse;
import fr.suivicandidatures.application.JobApplicationService;
import fr.suivicandidatures.emailimport.ApplyRequest.Decision;
import fr.suivicandidatures.emailimport.PreviewRow.Action;
import fr.suivicandidatures.emailimport.PreviewRow.Candidate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailImportService {

    private final JobApplicationService applications;
    private final ImportedEmailChangeRepository imported;

    public EmailImportService(JobApplicationService applications, ImportedEmailChangeRepository imported) {
        this.applications = applications;
        this.imported = imported;
    }

    /** N'écrit rien. */
    @Transactional(readOnly = true)
    public List<PreviewRow> preview(Long userId, List<EmailChange> changes) {
        List<JobApplicationResponse> existing = applications.search(userId, null, "", false);
        Set<String> alreadyApplied = appliedFingerprints(userId);
        return changes.stream()
                .map(change -> alreadyApplied.contains(EmailMatcher.fingerprint(change))
                        ? new PreviewRow(change, Action.UP_TO_DATE, null, List.of())
                        : preview(change, existing))
                .toList();
    }

    private static PreviewRow preview(EmailChange change, List<JobApplicationResponse> existing) {
        EmailMatcher.Match match = EmailMatcher.match(change, existing);
        List<Candidate> candidates = match.candidates().stream()
                .map(application -> new Candidate(application.id(), application.position(), application.status(),
                        application.appliedOn(), changesTo(application, change)))
                .toList();
        if (!match.sure()) {
            return new PreviewRow(change, Action.CHOOSE, null, candidates);
        }
        if (candidates.isEmpty() || !EmailMatcher.samePosition(change, match.candidates().getFirst())) {
            return new PreviewRow(change, Action.CREATE, null, candidates);
        }
        Candidate target = candidates.getFirst();
        Action action = target.changes().isEmpty() ? Action.UP_TO_DATE : Action.UPDATE;
        return new PreviewRow(change, action, target.id(), candidates);
    }

    /** Tout est appliqué, ou rien en cas d'erreur. Les changements sont recalculés sur l'état actuel. */
    @Transactional
    public ApplyResponse apply(Long userId, List<Decision> decisions) {
        Set<String> alreadyApplied = appliedFingerprints(userId);
        int created = 0;
        int updated = 0;
        int unchanged = 0;
        List<Decision> oldestFirst = decisions.stream()
                .sorted(Comparator.comparing((Decision decision) -> decision.change().eventOn()))
                .toList();
        for (Decision decision : oldestFirst) {
            EmailChange change = decision.change();
            String fingerprint = EmailMatcher.fingerprint(change);
            if (!alreadyApplied.add(fingerprint)) {
                unchanged++;
                continue;
            }
            Long applicationId = decision.applicationId();
            if (applicationId == null) {
                JobApplicationRequest request = EmailMerger.toNewApplication(change);
                applicationId = applications.create(userId, request, ChangeOrigin.EMAIL).id();
                created++;
            } else {
                JobApplicationResponse current = applications.get(userId, applicationId);
                if (changesTo(current, change).isEmpty()) {
                    unchanged++;
                } else {
                    applications.update(userId, applicationId, EmailMerger.merge(current, change), ChangeOrigin.EMAIL);
                    updated++;
                }
            }
            imported.save(new ImportedEmailChange(userId, applicationId, fingerprint));
        }
        return new ApplyResponse(created, updated, unchanged);
    }

    private Set<String> appliedFingerprints(Long userId) {
        return imported.findByUserId(userId).stream()
                .map(ImportedEmailChange::getFingerprint)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private static List<FieldChange> changesTo(JobApplicationResponse current, EmailChange change) {
        return ApplicationHistory.diff(current, current.with(EmailMerger.merge(current, change)));
    }
}
