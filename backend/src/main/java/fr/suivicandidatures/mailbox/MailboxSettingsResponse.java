package fr.suivicandidatures.mailbox;

/** Le mot de passe n'est jamais renvoyé, même chiffré. */
public record MailboxSettingsResponse(String host, int port, String username) {
}
