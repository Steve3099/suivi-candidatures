package fr.suivicandidatures.emailimport;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.JobApplicationRequest;
import fr.suivicandidatures.application.JobApplicationResponse;

/** Complète une candidature avec un e-mail, sans jamais effacer ce que l'utilisateur a saisi. */
final class EmailMerger {

    private static final int MAX_NOTES = 4000;

    private EmailMerger() {
    }

    static JobApplicationRequest toNewApplication(EmailChange change) {
        return new JobApplicationRequest(change.company(), change.position(), change.location(), null,
                change.source(), change.status(), change.appliedOn(), null, change.notes());
    }

    static JobApplicationRequest merge(JobApplicationResponse current, EmailChange change) {
        return new JobApplicationRequest(
                current.company(),
                current.position(),
                firstKnown(current.location(), change.location()),
                current.offerUrl(),
                firstKnown(current.source(), change.source()),
                mostAdvanced(current.status(), change.status()),
                firstKnown(current.appliedOn(), change.appliedOn()),
                current.followUpOn(),
                appendNotes(current.notes(), change.notes()));
    }

    private static <T> T firstKnown(T current, T incoming) {
        return current != null ? current : incoming;
    }

    /** Un e-mail ancien ne doit pas faire reculer une candidature. */
    private static ApplicationStatus mostAdvanced(ApplicationStatus current, ApplicationStatus incoming) {
        return progress(incoming) >= progress(current) ? incoming : current;
    }

    private static int progress(ApplicationStatus status) {
        return switch (status) {
            case TO_SEND -> 0;
            case SENT -> 1;
            case INTERVIEW -> 2;
            case OFFER, REJECTED -> 3;
        };
    }

    private static String appendNotes(String current, String incoming) {
        if (current == null || incoming == null) {
            return firstKnown(current, incoming);
        }
        String appended = current + "\n" + incoming;
        return current.contains(incoming) || appended.length() > MAX_NOTES ? current : appended;
    }
}
