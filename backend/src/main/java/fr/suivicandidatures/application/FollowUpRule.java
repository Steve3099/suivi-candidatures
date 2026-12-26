package fr.suivicandidatures.application;

import java.time.LocalDate;
import java.util.Set;

/** Une relance est due si sa date est atteinte et si l'entreprise n'a pas encore donné sa réponse finale. */
final class FollowUpRule {

    static final Set<ApplicationStatus> WAITING_FOR_ANSWER =
            Set.of(ApplicationStatus.SENT, ApplicationStatus.INTERVIEW);

    private FollowUpRule() {
    }

    static boolean isDue(ApplicationStatus status, LocalDate followUpOn, LocalDate today) {
        return followUpOn != null && !followUpOn.isAfter(today) && WAITING_FOR_ANSWER.contains(status);
    }
}
