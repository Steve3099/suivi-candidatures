package fr.suivicandidatures.application;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record JobApplicationRequest(
        @NotBlank(message = "L'entreprise est obligatoire")
        @Size(max = 150, message = "150 caractères au maximum")
        String company,

        @NotBlank(message = "Le poste est obligatoire")
        @Size(max = 150, message = "150 caractères au maximum")
        String position,

        @Size(max = 150, message = "150 caractères au maximum")
        String location,

        @Size(max = 1000, message = "1000 caractères au maximum")
        @Pattern(regexp = "(?i)https?://\\S+", message = "Le lien doit commencer par http:// ou https://")
        String offerUrl,

        OfferSource source,

        @NotNull(message = "Le statut est obligatoire")
        ApplicationStatus status,

        LocalDate appliedOn,

        LocalDate followUpOn,

        @Size(max = 4000, message = "4000 caractères au maximum")
        String notes) {

    /** Un champ facultatif laissé vide dans le formulaire est enregistré comme absent. */
    public JobApplicationRequest {
        location = blankToNull(location);
        offerUrl = blankToNull(offerUrl);
        notes = blankToNull(notes);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
