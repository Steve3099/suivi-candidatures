package fr.suivicandidatures.mailbox;

import java.time.LocalDate;

/**
 * E-mail réduit à ce qui sert à le reconnaître. Contenu non fiable : n'importe qui peut l'écrire.
 *
 * @param text texte du message, avec un retour à la ligne entre les blocs
 */
record MailMessage(String fromAddress, String fromName, String subject, String text, LocalDate receivedOn) {
}
