package fr.suivicandidatures.mailbox;

import java.time.LocalDate;
import java.util.List;
import java.util.function.BiPredicate;

import jakarta.mail.search.SearchTerm;

interface MailboxReader {

    /** @throws MailboxException si la connexion est refusée */
    void checkConnection(MailboxAccount account);

    /**
     * Renvoie des e-mails reçus depuis cette date.
     *
     * @param search       recherche faite par le serveur
     * @param worthReading reçoit l'expéditeur et l'objet ; le contenu n'est téléchargé que si la réponse est vraie
     */
    List<MailMessage> read(MailboxAccount account, LocalDate since, SearchTerm search,
            BiPredicate<String, String> worthReading);
}
