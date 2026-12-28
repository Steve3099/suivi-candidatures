package fr.suivicandidatures.mailbox;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** @param password vide pour garder celui déjà enregistré */
public record MailboxSettingsRequest(
        @NotBlank(message = "Le serveur est obligatoire")
        @Size(max = 253, message = "253 caractères au maximum")
        @Pattern(regexp = "\\s*[A-Za-z0-9.-]*\\s*", message = "Le nom du serveur est invalide")
        String host,

        @Min(value = 1, message = "Le port est invalide")
        @Max(value = 65535, message = "Le port est invalide")
        int port,

        @NotBlank(message = "L'adresse e-mail est obligatoire")
        @Size(max = 254, message = "254 caractères au maximum")
        String username,

        @Size(max = 200, message = "200 caractères au maximum")
        String password) {

    public MailboxSettingsRequest {
        host = host == null ? null : host.trim();
        username = username == null ? null : username.trim();
    }

    /** Le mot de passe ne doit jamais se retrouver dans les journaux. */
    @Override
    public String toString() {
        return "MailboxSettingsRequest[host=%s, port=%d]".formatted(host, port);
    }
}
