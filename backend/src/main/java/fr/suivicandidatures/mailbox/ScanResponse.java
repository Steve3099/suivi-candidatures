package fr.suivicandidatures.mailbox;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import fr.suivicandidatures.emailimport.PreviewRow;

/**
 * Résultat d'une lecture de la boîte.
 *
 * @param rows     changements proposés, à confirmer
 * @param subjects objet de l'e-mail à l'origine de chaque changement, par numéro de ligne
 * @param toRead   e-mails que l'utilisateur doit lire lui-même
 */
public record ScanResponse(List<PreviewRow> rows, Map<Integer, String> subjects, List<MailToRead> toRead) {

    /** @param reason pourquoi aucun changement n'est proposé */
    public record MailToRead(String sender, String subject, LocalDate receivedOn, String reason) {
    }
}
