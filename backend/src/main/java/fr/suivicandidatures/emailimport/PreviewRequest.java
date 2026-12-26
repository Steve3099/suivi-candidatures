package fr.suivicandidatures.emailimport;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Contenu du fichier importé. */
public record PreviewRequest(
        @NotNull(message = "L'origine est obligatoire")
        @Pattern(regexp = "EMAIL", message = "L'origine doit être EMAIL")
        String origin,

        @NotEmpty(message = "Le fichier ne contient aucun changement")
        @Size(max = 500, message = "500 changements au maximum")
        List<@NotNull(message = "Ligne vide") @Valid EmailChange> changes) {
}
