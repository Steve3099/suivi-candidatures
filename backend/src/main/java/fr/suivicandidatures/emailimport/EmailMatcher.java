package fr.suivicandidatures.emailimport;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import fr.suivicandidatures.application.JobApplicationResponse;
import fr.suivicandidatures.common.TextNormalizer;

/** Retrouve la candidature dont parle un e-mail. */
final class EmailMatcher {

    private static final String UNKNOWN_POSITION = "poste a preciser";

    /** @param sure faux si l'utilisateur doit choisir parmi les candidatures possibles */
    record Match(boolean sure, List<JobApplicationResponse> candidates) {
    }

    private EmailMatcher() {
    }

    static Match match(EmailChange change, List<JobApplicationResponse> applications) {
        List<JobApplicationResponse> sameCompany = applications.stream()
                .filter(application -> normalize(application.company()).equals(normalize(change.company())))
                .toList();
        String position = normalize(change.position());
        List<JobApplicationResponse> samePosition = sameCompany.stream()
                .filter(application -> normalize(application.position()).equals(position))
                .toList();

        if (samePosition.isEmpty()) {
            // Autre poste dans la même entreprise : une nouvelle candidature, sauf si un poste est inconnu.
            boolean unknownPosition = position.equals(UNKNOWN_POSITION) || sameCompany.stream()
                    .anyMatch(application -> normalize(application.position()).equals(UNKNOWN_POSITION));
            return new Match(sameCompany.isEmpty() || !unknownPosition, sameCompany);
        }
        if (change.appliedOn() != null) {
            List<JobApplicationResponse> sameDate = samePosition.stream()
                    .filter(application -> change.appliedOn().equals(application.appliedOn()))
                    .toList();
            if (sameDate.size() == 1) {
                return new Match(true, sameDate);
            }
            // Dates d'envoi différentes : peut-être une deuxième candidature au même poste.
            boolean dateUnknown = samePosition.size() == 1 && samePosition.getFirst().appliedOn() == null;
            return new Match(dateUnknown, samePosition);
        }
        return new Match(samePosition.size() == 1, samePosition);
    }

    static boolean samePosition(EmailChange change, JobApplicationResponse application) {
        return normalize(change.position()).equals(normalize(application.position()));
    }

    /** Identifie un changement d'un fichier à l'autre ; « ref » n'est qu'un numéro de ligne. */
    static String fingerprint(EmailChange change) {
        String key = String.join("|", normalize(change.company()), normalize(change.position()),
                change.status().name(), change.eventOn().toString(), String.valueOf(change.appliedOn()));
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Sans casse, accents, ponctuation ni « H/F ». Entre dans l'empreinte : ne pas changer le résultat. */
    static String normalize(String text) {
        String withoutGender = TextNormalizer.withoutAccents(text)
                .replaceAll("\\b(h\\s*/\\s*f|f\\s*/\\s*h)(\\s*/\\s*x)?\\b", " ");
        return TextNormalizer.simplify(withoutGender);
    }
}
