package fr.suivicandidatures.emailimport;

import java.time.LocalDate;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.OfferSource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Ce qu'un e-mail apprend sur une candidature. Contenu non fiable : il est nettoyé et validé. */
public record EmailChange(
        @NotNull(message = "La référence est obligatoire")
        Integer ref,

        @NotBlank(message = "L'entreprise est obligatoire")
        @Size(max = 150, message = "150 caractères au maximum")
        String company,

        @NotBlank(message = "Le poste est obligatoire")
        @Size(max = 150, message = "150 caractères au maximum")
        String position,

        @Size(max = 150, message = "150 caractères au maximum")
        String location,

        OfferSource source,

        @NotNull(message = "Le statut est obligatoire")
        ApplicationStatus status,

        LocalDate appliedOn,

        @NotNull(message = "La date de l'e-mail est obligatoire")
        LocalDate eventOn,

        @Size(max = 4000, message = "4000 caractères au maximum")
        String notes) {

    /** Poste d'un e-mail qui n'indique pas l'intitulé. */
    public static final String UNKNOWN_POSITION = "Poste à préciser";

    public EmailChange {
        company = clean(company);
        position = clean(position);
        location = clean(location);
        notes = clean(notes);
    }

    /** Retire les caractères de contrôle, sauf les retours à la ligne. */
    private static String clean(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.replaceAll("[\\p{Cntrl}&&[^\n]]", " ").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }
}
