package fr.suivicandidatures.mailbox;

import static fr.suivicandidatures.application.ApplicationStatus.REJECTED;
import static fr.suivicandidatures.application.ApplicationStatus.SENT;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.OfferSource;
import fr.suivicandidatures.mailbox.JobMail.ToRead;
import fr.suivicandidatures.mailbox.JobMail.Update;

/**
 * Reconnaît les e-mails des principaux sites d'emploi à leur expéditeur, et les autres à leurs phrases.
 * Les liens ne sont jamais ouverts.
 */
final class JobMailParser {

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.MULTILINE;

    private static final Pattern TO_COMPLETE =
            regex("^(finalisez|confirmez|complétez) votre (dossier de )?candidature");
    private static final Pattern QUOTED_REPLY =
            regex("^(>.*|Le .+ a écrit ?:|On .+ wrote:|-+ ?Message d'origine.*|(De|From) ?: .+@.+)$");
    private static final Pattern APPLIED_ON = regex("^Applied on (\\w{3,9} \\d{1,2})");
    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    private JobMailParser() {
    }

    /** Vide si l'e-mail ne concerne pas une candidature. */
    static Optional<JobMail> parse(MailMessage original) {
        MailMessage mail = clean(original);
        String sender = mail.fromAddress();
        if (TO_COMPLETE.matcher(mail.subject()).find()) {
            return toRead(mail, "Candidature à finaliser");
        }
        return switch (sender) {
            case "jobs-noreply@linkedin.com" -> linkedIn(mail);
            case "indeedapply@indeed.com" -> indeedSent(mail);
            case "noreply@indeed.com" -> indeedAnswer(mail);
            case "no-reply@indeed.com" -> mail.subject().startsWith("Nouveau message")
                    ? toRead(mail, "Message à lire sur Indeed") : Optional.empty();
            case "contact@emails.hellowork.com" -> helloWorkSent(mail);
            case "info@emails.hellowork.com" -> toRead(mail, "Avertissement de HelloWork sur cette offre");
            case "no-reply@apec.fr" -> apec(mail);
            case "contact@labonneboite.francetravail.fr" -> bonneBoite(mail);
            case "nepasrepondre@message.francetravail.fr" -> toRead(mail, "Courrier à lire sur francetravail.fr");
            case "jobs@free-work.com" -> freeWork(mail);
            default -> other(mail);
        };
    }

    private static Optional<JobMail> linkedIn(MailMessage mail) {
        String company = find(mail.subject(), "your application was sent to (.+)$");
        if (company != null) {
            LinkedInOffer offer = linkedInOffer(mail, company);
            return update(mail, company, offer.position(), offer.location(), OfferSource.LINKEDIN, SENT);
        }
        // L'objet est neutre, mais LinkedIn ne l'emploie que pour les refus. Le poste peut contenir « at ».
        Matcher rejection = regex("^Your application to (.+) at (.+?)$").matcher(mail.subject());
        if (rejection.find()) {
            String location = linkedInOffer(mail, rejection.group(2)).location();
            return Optional.of(new Update(mail, text(rejection.group(2)), position(rejection.group(1)), location,
                    OfferSource.LINKEDIN, REJECTED, linkedInDate(mail)));
        }
        return toRead(mail, "E-mail LinkedIn non reconnu");
    }

    /** Le poste, puis « Entreprise · Ville (Hybrid) » ou, en texte simple, une ligne chacun. */
    private static LinkedInOffer linkedInOffer(MailMessage mail, String company) {
        List<String> lines = mail.text().lines().toList();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            boolean separateLines = line.equalsIgnoreCase(company) && i + 1 < lines.size();
            if (separateLines || line.toLowerCase().startsWith(company.toLowerCase() + " · ")) {
                String place = separateLines ? lines.get(i + 1) : line.substring(company.length() + 3);
                return new LinkedInOffer(position(lines.get(i - 1)), city(place));
            }
        }
        return new LinkedInOffer(null, null);
    }

    private record LinkedInOffer(String position, String location) {
    }

    /** « Applied on Dec 23 », sans année. */
    private static LocalDate linkedInDate(MailMessage mail) {
        String date = find(mail.text(), APPLIED_ON);
        if (date == null) {
            return null;
        }
        try {
            String shortMonth = date.replaceFirst("^(\\w{3})\\w*", "$1");
            LocalDate day = MonthDay.parse(shortMonth, MONTH_DAY).atYear(mail.receivedOn().getYear());
            return day.isAfter(mail.receivedOn()) ? day.minusYears(1) : day;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static Optional<JobMail> indeedSent(MailMessage mail) {
        String position = find(mail.subject(), "^Candidatures? via Indeed ?: (.+)$");
        String company = find(mail.text(), "ont été envoyés à (.+?)\\. Bonne chance");
        // « Exemple Tech - 69003 Lyon »
        String line = company == null
                ? find(mail.text(), "^Candidature envoyée\\n.+\\n(.+)$")
                : find(mail.text(), "^(" + Pattern.quote(company) + " - .+)$");
        String location = null;
        if (line != null && line.contains(" - ")) {
            int separator = line.lastIndexOf(" - ");
            location = city(line.substring(separator + 3));
            company = company == null ? line.substring(0, separator) : company;
        }
        return update(mail, company == null ? line : company, position, location, OfferSource.INDEED, SENT);
    }

    private static Optional<JobMail> indeedAnswer(MailMessage mail) {
        String company = find(mail.subject(), "candidature auprès de (.+)$");
        if (company == null || MailStatus.of(mail.subject(), mail.text()) != MailStatus.REJECTED) {
            return toRead(mail, "Réponse à lire");
        }
        String position = find(mail.text(), "\\bposte (?:de |d')?(.+?) chez " + Pattern.quote(company));
        return update(mail, company, position == null ? positionIn(mail) : position, null, OfferSource.INDEED,
                REJECTED);
    }

    private static Optional<JobMail> helloWorkSent(MailMessage mail) {
        String company = find(mail.subject(), "candidature est arrivée chez (.+)$");
        String position = find(mail.text(), "^[\"«“] ?(.+?) ?[\"»”] pour l'entreprise ");
        return company == null ? Optional.empty()
                : update(mail, company, position, null, OfferSource.HELLOWORK, SENT);
    }

    /** Le texte recopie toute l'offre : seul l'objet est sûr. */
    private static Optional<JobMail> apec(MailMessage mail) {
        Matcher subject = regex("offre d'emploi N° ?\\S+ - (.+?) - (.+)$").matcher(mail.subject());
        if (subject.find()) {
            return update(mail, subject.group(1), subject.group(2), null, OfferSource.APEC, SENT);
        }
        String position = find(mail.subject(), "candidature pour être (.+)$");
        return position == null ? Optional.empty()
                : update(mail, find(mail.text(), "\\bchez (.+?), tous les candidats"), position, null,
                        OfferSource.APEC, SENT);
    }

    private static Optional<JobMail> bonneBoite(MailMessage mail) {
        Matcher sent = regex("candidature à l'entreprise (.+?)(?: - ([^-\\n]+?))? pour le poste de (.+?)\\.?$")
                .matcher(mail.text());
        return sent.find()
                ? update(mail, sent.group(1), sent.group(3), sent.group(2), OfferSource.FRANCE_TRAVAIL, SENT)
                : toRead(mail, "E-mail de La Bonne Boîte non reconnu");
    }

    private static Optional<JobMail> freeWork(MailMessage mail) {
        String company = find(mail.text(), "transmise à (.+?) le \\d{2}/\\d{2}/\\d{4}");
        String position = find(mail.subject(), "Confirmation de votre candidature (.+)$");
        return company == null ? Optional.empty() : update(mail, company, position, null, OfferSource.OTHER, SENT);
    }

    /** Logiciels de recrutement et réponses directes. */
    private static Optional<JobMail> other(MailMessage mail) {
        boolean helloWork = mail.fromAddress().endsWith("@reply.hellowork.com");
        boolean aboutApplication = regex("candidature|your application|applying|application (to|for|update)")
                .matcher(mail.subject()).find();
        MailStatus status = MailStatus.of(mail.subject(), mail.text());
        if (status == MailStatus.INTERVIEW) {
            return toRead(mail, "Entretien possible");
        }
        if (!aboutApplication && !helloWork && !regex("candidature|your application").matcher(mail.text()).find()) {
            return Optional.empty();
        }
        if (status == MailStatus.UNKNOWN) {
            return aboutApplication ? toRead(mail, "Réponse à lire") : Optional.empty();
        }
        return update(mail, CompanyFinder.find(mail), positionIn(mail), null,
                helloWork ? OfferSource.HELLOWORK : null, status == MailStatus.REJECTED ? REJECTED : SENT);
    }

    private static final String POSITION_END = "(?: chez | au sein | et nous| nous est| au | at |(?-i: à \\p{Lu})"
            + "| role\\b| position\\b| job\\b| \\(ref| - candidature|[,;!?)»\"](?:\\s|$)|\\.(?:\\s|$)|$)";

    private static final List<Pattern> POSITIONS_IN_SUBJECT = List.of(
            regex("^(.+?) - (?:votre candidature a|candidature (?:refusée|non retenue))"),
            regex("candidature(?: bien reçue)? pour (?:être |le poste |l'offre )?(?:de |d')?(.+?)" + POSITION_END),
            regex("(?:poste|offre|annonce) (?:de |d')?\\(?(.+?)" + POSITION_END),
            regex("candidature [–-] (?:offre \\S+ [–-] )?(.+)$"),
            regex("^votre candidature (.+?) chez "),
            regex("^candidature (.+)$"));

    private static final List<Pattern> POSITIONS_IN_TEXT = List.of(
            regex("Candidature : .+ - R[-\\d]+ (.+?) le \\d{2}/\\d{2}/\\d{4}"),
            regex("(?:au|pour le|du) poste (?:de |d'|: )?[\"«“]? ?(.+?)" + POSITION_END),
            regex("(?:à|pour) (?:notre|l') ?(?:offre|annonce) (?:de |d'|: )?[\"«“]? ?(.+?)" + POSITION_END),
            regex("(?:application for|applying (?:for|to)|apply for) (?:the |our )?(.+?)" + POSITION_END));

    private static String positionIn(MailMessage mail) {
        String position = firstPosition(POSITIONS_IN_SUBJECT, mail.subject());
        return position != null ? position : firstPosition(POSITIONS_IN_TEXT, mail.text());
    }

    private static String firstPosition(List<Pattern> patterns, String text) {
        return patterns.stream()
                .map(pattern -> position(find(text, pattern)))
                .filter(position -> position != null)
                .findFirst().orElse(null);
    }

    /** Null si le texte trouvé n'est visiblement pas un intitulé de poste. */
    private static String position(String found) {
        String position = text(found);
        if (position == null || position.length() < 3
                || regex("^(a |à |au |auprès|chez |ce |cette |ci-|de |est |et |le |la |nous|notre|spontanée|suivant"
                        + "|this |that |a position|us\\b|your |vous|n°|[^\\p{L}]+$)").matcher(position).find()) {
            return null;
        }
        return position;
    }

    private static Optional<JobMail> update(MailMessage mail, String company, String position, String location,
            OfferSource source, ApplicationStatus status) {
        if (text(company) == null) {
            return toRead(mail, status == REJECTED ? "Refus d'une entreprise non reconnue" : "Entreprise non reconnue");
        }
        return Optional.of(new Update(mail, text(company), position(position), text(location), source, status,
                status == SENT ? mail.receivedOn() : null));
    }

    private static Optional<JobMail> toRead(MailMessage mail, String reason) {
        return Optional.of(new ToRead(mail, reason));
    }

    /** « 69003 Lyon », « Lyon, 69 », « Strasbourg (67) » et « Paris, Île-de-France, France » : la ville seule. */
    private static String city(String place) {
        return text(place.replaceFirst("^\\d{5} ", "").replaceFirst(" ?\\(.*$", "").replaceFirst(",.*$", ""));
    }

    /** Une seule ligne, de 150 caractères au plus ; null si elle est vide. */
    private static String text(String value) {
        if (value == null) {
            return null;
        }
        String text = value.replaceAll("\\s+", " ").replaceAll(" (?=[·.](?:e|se|rice|ne)\\b)", "")
                .replaceAll("^[\\s\"«“(]+|[\\s\"»”:–-]+$", "");
        if (text.endsWith(")") && !text.contains("(")) {
            text = text.substring(0, text.length() - 1);
        }
        return text.isBlank() ? null : text.substring(0, Math.min(text.length(), 150));
    }

    /** Dans une réponse, retire le message cité : ce sont les mots du candidat. */
    private static MailMessage clean(MailMessage mail) {
        String text = mail.text().replace('’', '\'');
        Matcher quoted = QUOTED_REPLY.matcher(text);
        return new MailMessage(mail.fromAddress().toLowerCase(Locale.ROOT), mail.fromName().replace('’', '\''),
                mail.subject().replace('’', '\'').replaceAll("\\s+", " ").strip(),
                quoted.find() ? text.substring(0, quoted.start()) : text, mail.receivedOn());
    }

    private static Pattern regex(String expression) {
        return Pattern.compile(expression, FLAGS);
    }

    private static String find(String text, String expression) {
        return find(text, regex(expression));
    }

    private static String find(String text, Pattern pattern) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }
}
