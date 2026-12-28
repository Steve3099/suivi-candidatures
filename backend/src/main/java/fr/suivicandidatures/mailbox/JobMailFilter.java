package fr.suivicandidatures.mailbox;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import jakarta.mail.search.FromStringTerm;
import jakarta.mail.search.OrTerm;
import jakarta.mail.search.SearchTerm;
import jakarta.mail.search.SubjectTerm;

/** Choisit les e-mails qui peuvent parler d'une candidature. Les autres ne sont pas téléchargés. */
final class JobMailFilter {

    private static final List<String> SUBJECT_WORDS =
            List.of("candidature", "application", "applying", "recrutement", "entretien", "interview");

    /** Leurs objets ne contiennent pas toujours un des mots ci-dessus. */
    private static final List<String> SENDERS =
            List.of("indeedapply@indeed.com", "reply.hellowork.com", "nepasrepondre@message.francetravail.fr");

    static final SearchTerm SEARCH = new OrTerm(Stream.concat(
                    SUBJECT_WORDS.stream().map(SubjectTerm::new),
                    SENDERS.stream().map(FromStringTerm::new))
            .toArray(SearchTerm[]::new));

    /** Alertes, publicités et messages du conseiller France Travail. */
    private static final Pattern IGNORED_SENDERS = Pattern.compile(
            "@(jobalert|match)\\.indeed\\.com$|^login@indeed\\.com$|^jobalerts-noreply@linkedin\\.com$"
                    + "|@(alerts\\.talent|(.+\\.)?meteojob|(.+\\.)?jobijoba)\\.com$|[@.](myjobboard\\.fr|tekkit\\.io)$"
                    + "|@compte\\.lesjeudis\\.com$|^(profile|contact|account)@free-work\\.com$"
                    + "|@(email|usager|incubateur|satisfaction)\\.francetravail\\.fr$|@otp\\.workday\\.com$",
            Pattern.CASE_INSENSITIVE);

    /** Comptes, codes, données personnelles, enquêtes : rien sur l'avancement d'une candidature. */
    private static final Pattern IGNORED_SUBJECTS = Pattern.compile(
            "passcode|one-time|verify your|mot de passe|code de (vérification|connexion)|confidentialité"
                    + "|données personnelles|conservation de vos|vivier|votre avis|incident de sécurité"
                    + "|a été fermée|rendez-vous d'accompagnement|suite à votre entretien, quelles",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private JobMailFilter() {
    }

    static boolean isWorthReading(String sender, String subject) {
        if (IGNORED_SENDERS.matcher(sender).find()
                || IGNORED_SUBJECTS.matcher(subject.replace('’', '\'')).find()) {
            return false;
        }
        // LinkedIn envoie aussi des suggestions d'offres depuis cette adresse.
        return !sender.equalsIgnoreCase("jobs-noreply@linkedin.com")
                || subject.toLowerCase().contains("your application") || subject.toLowerCase().contains("candidature");
    }
}
