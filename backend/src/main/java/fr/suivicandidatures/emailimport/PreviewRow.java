package fr.suivicandidatures.emailimport;

import java.time.LocalDate;
import java.util.List;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.HistoryEntry.FieldChange;

/**
 * Ce que donnerait un changement s'il était appliqué.
 *
 * @param targetId   candidature reconnue ; null s'il faut en créer une ou choisir
 * @param candidates candidatures possibles, avec ce qui changerait dans chacune
 */
public record PreviewRow(EmailChange change, Action action, Long targetId, List<Candidate> candidates) {

    public enum Action {
        CREATE,
        UPDATE,
        UP_TO_DATE,
        CHOOSE
    }

    public record Candidate(Long id, String position, ApplicationStatus status, LocalDate appliedOn,
            List<FieldChange> changes) {
    }
}
