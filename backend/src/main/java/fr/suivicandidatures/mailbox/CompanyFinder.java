package fr.suivicandidatures.mailbox;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import fr.suivicandidatures.common.TextNormalizer;

/** Retrouve l'entreprise dans l'objet, puis dans le nom de l'expéditeur, puis dans son adresse. */
final class CompanyFinder {

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

    /** L'entreprise commence par une majuscule ou un chiffre : « chez nous » ne compte pas. */
    private static final List<Pattern> IN_SUBJECT = List.of(
            Pattern.compile("\\bchez ((?-i:[\\p{Lu}\\d]).+?)(?: n'est pas| a |[ ]?[!?]|\\.?$)", FLAGS),
            Pattern.compile("\\b(?:application|applying) to ((?-i:[\\p{Lu}\\d]).+?)(?:[ ]?[!?]|\\.?$)", FLAGS),
            Pattern.compile("^\\[?(.+?)\\]?(?: -| //)? (?:Application Update|Recrutement$|Prise en compte|Candidature non)",
                    FLAGS),
            Pattern.compile("^(.+?) - (?:Suite|Votre réponse)", FLAGS));

    private static final Pattern TEAM = Pattern.compile(
            "^(?:l')?(?:équipe|service|team)? ?(?:de |du )?(?:recrutement|recruitment|recruiting|rh|talent acquisition|carrières?)"
                    + " (?:de |d'|chez |at |- )?"
                    + "|[ -]+(?:recrutement|recruitment|recruiting|careers?|carrières?|jobs|talent acquisition|hiring team|rh)$"
                    + "| via .+$", FLAGS);
    private static final Pattern NOT_A_NAME = Pattern.compile(
            "^(?:no-?reply|ne-?pas-?repondre|notifications?|recrutement|recruiting|recruitment|rh|jobs?|careers?|contact"
                    + "|candidatures?|info|smartrecruiters|teamtailor|workday|taleez|lever|ashby|workable|softy|marvin"
                    + "|nicoka|beetween|talentsoft|digitalrecruiters|recruitee|homerun|zoho recruit|hr|talent)$|@", FLAGS);

    /** Domaines partagés : leur nom n'est pas celui de l'entreprise. */
    private static final Pattern SHARED_DOMAIN = Pattern.compile(
            "(?:^|\\.)(?:gmail|googlemail|outlook|hotmail|live|yahoo|icloud|orange|free|sfr|laposte|protonmail|proton"
                    + "|smartrecruiters|lever|ashbyhq|workablemail|taleez|digitalrecruiters|softy|recruitee-email"
                    + "|marvinrecruiter|nicoka|beetween-software|viazohorecruit|greenhouse|greenhouse-mail|hellowork"
                    + "|indeed|linkedin|welcometothejungle|francetravail|apec|free-work)\\.[a-z]{2,4}$", FLAGS);
    /** Ici, l'entreprise est dans l'adresse : exemple@myworkday.com ou nom@exemple.teamtailor-mail.com. */
    private static final Pattern IN_ADDRESS = Pattern.compile(
            "^([^@]+)@(?:myworkday|talent-soft|emails\\.homerun)\\.[a-z]+$|@([^.]+)\\.teamtailor-mail\\.com$", FLAGS);

    private CompanyFinder() {
    }

    /** Null si rien n'est sûr. */
    static String find(MailMessage mail) {
        for (Pattern pattern : IN_SUBJECT) {
            Matcher matcher = pattern.matcher(mail.subject());
            if (matcher.find() && !matcher.group(1).toLowerCase().contains("candidature")) {
                return matcher.group(1);
            }
        }
        String name = fromSenderName(mail);
        return name != null ? name : fromAddress(mail.fromAddress());
    }

    private static String fromSenderName(MailMessage mail) {
        // « Camille Exemple - Exemple Tech »
        String name = mail.fromName().replaceFirst("^.+ [-–|] (?=\\S)", "");
        name = TEAM.matcher(name).replaceAll("").strip();
        return name.length() < 2 || NOT_A_NAME.matcher(name).find() || isPerson(name, mail.fromAddress()) ? null : name;
    }

    /** « Camille Exemple » écrit depuis camille.exemple@… : c'est une personne, pas l'entreprise. */
    private static boolean isPerson(String name, String address) {
        String mailbox = TextNormalizer.simplify(address.replaceFirst("@.*$", "")).replace(" ", "");
        String[] words = TextNormalizer.simplify(name).split(" ");
        return words.length > 1 && (Arrays.stream(words).allMatch(mailbox::contains)
                || mailbox.equals(words[0]) || mailbox.equals(words[0].charAt(0) + words[words.length - 1]));
    }

    private static String fromAddress(String address) {
        Matcher known = IN_ADDRESS.matcher(address);
        if (known.find()) {
            String company = known.group(1) != null ? known.group(1) : known.group(2);
            return NOT_A_NAME.matcher(company).find() ? null : capitalize(company);
        }
        String domain = address.replaceFirst("^.*@", "");
        String[] labels = domain.split("\\.");
        return labels.length < 2 || SHARED_DOMAIN.matcher(domain).find() ? null : capitalize(labels[labels.length - 2]);
    }

    private static String capitalize(String name) {
        return name.isEmpty() ? null : name.substring(0, 1).toUpperCase() + name.substring(1);
    }
}
