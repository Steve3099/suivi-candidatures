package fr.suivicandidatures.application;

import java.time.Instant;
import java.util.List;

/** Un enregistrement de la candidature, avec tous les champs qu'il a changés. */
public record HistoryEntry(Instant changedAt, ChangeOrigin origin, List<FieldChange> changes) {

    public record FieldChange(ChangedField field, String oldValue, String newValue) {
    }
}
