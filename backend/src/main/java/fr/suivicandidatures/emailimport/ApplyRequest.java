package fr.suivicandidatures.emailimport;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Changements confirmés par l'utilisateur. */
public record ApplyRequest(
        @NotEmpty(message = "Aucun changement à appliquer")
        @Size(max = 500, message = "500 changements au maximum")
        List<@NotNull(message = "Ligne vide") @Valid Decision> decisions) {

    /** @param applicationId candidature à mettre à jour ; null pour en créer une */
    public record Decision(@NotNull(message = "Changement manquant") @Valid EmailChange change, Long applicationId) {
    }
}
