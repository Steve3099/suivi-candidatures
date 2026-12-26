package fr.suivicandidatures.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.suivicandidatures.application.HistoryEntry.FieldChange;

import org.springframework.stereotype.Service;

/** Écrit et relit l'historique d'une candidature. */
@Service
public class ApplicationHistory {

    private final ApplicationChangeRepository repository;

    public ApplicationHistory(ApplicationChangeRepository repository) {
        this.repository = repository;
    }

    void recordCreation(JobApplicationResponse created, ChangeOrigin origin, Instant now) {
        repository.save(new ApplicationChange(created.id(), now, origin, ChangedField.CREATION,
                null, created.status().name()));
    }

    void recordUpdate(JobApplicationResponse before, JobApplicationResponse after, ChangeOrigin origin, Instant now) {
        repository.saveAll(diff(before, after).stream()
                .map(change -> new ApplicationChange(after.id(), now, origin, change.field(),
                        change.oldValue(), change.newValue()))
                .toList());
    }

    /** Ne retient que les champs dont la valeur est différente. */
    public static List<FieldChange> diff(JobApplicationResponse before, JobApplicationResponse after) {
        List<FieldChange> changes = new ArrayList<>();
        for (ChangedField field : ChangedField.values()) {
            Object oldValue = field.read(before);
            Object newValue = field.read(after);
            if (!Objects.equals(oldValue, newValue)) {
                changes.add(new FieldChange(field, toText(field, oldValue), toText(field, newValue)));
            }
        }
        return changes;
    }

    /** Du plus récent au plus ancien ; les champs changés ensemble sont regroupés. */
    List<HistoryEntry> read(Long applicationId) {
        Map<Instant, HistoryEntry> entries = new LinkedHashMap<>();
        for (ApplicationChange change : repository.findByApplicationIdOrderByChangedAtDescIdAsc(applicationId)) {
            entries.computeIfAbsent(change.getChangedAt(),
                            date -> new HistoryEntry(date, change.getOrigin(), new ArrayList<>()))
                    .changes()
                    .add(new FieldChange(change.getField(), change.getOldValue(), change.getNewValue()));
        }
        return List.copyOf(entries.values());
    }

    /** Les notes peuvent être longues : l'historique retient qu'elles ont changé, pas leur texte. */
    private static String toText(ChangedField field, Object value) {
        return value == null || field == ChangedField.NOTES ? null : value.toString();
    }
}
