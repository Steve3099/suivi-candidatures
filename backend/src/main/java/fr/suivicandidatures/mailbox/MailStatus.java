package fr.suivicandidatures.mailbox;

import java.util.Arrays;
import java.util.regex.Pattern;

import fr.suivicandidatures.common.TextNormalizer;

/** Déduit de ses phrases ce que dit un e-mail de recrutement. */
enum MailStatus {
    REJECTED,
    INTERVIEW,
    RECEIVED,
    UNKNOWN;

    private static final Pattern REJECTION = any(
            "candidature n'a pas ete retenue", "candidature .{0,80}n'est pas retenue",
            "candidature (refusee|non retenue)",
            "n[e'] ?.{0,30}(pouvons|pourrons|allons|vais|donnerons|donnons).{0,40}(donner|de).{0,20} suite",
            "ne .{0,20}(pouvons|pourrons) .{0,20}repondre favorablement", "pas en mesure de donner (une )?suite",
            "pas ete possible de retenir votre", "n'avez pas ete (selectionne|retenu)",
            "(profil|candidature) .{0,60}ne correspond (malheureusement )?pas",
            "poursuivre .{0,40}avec d'autres (candidat|profil)", "choix s'est porte sur (un |d')autre",
            "poste ayant ete pourvu", "will not be moving forward", "not to move forward", "isn't an ideal fit");

    /** « Sans réponse sous trois semaines, considérez votre candidature non retenue » n'est pas un refus. */
    private static final Pattern CONDITIONAL = Pattern.compile(
            "\\b(si|sans|if)\\b.{0,80}\\b(reponse|retour|nouvelles?|contacte|selected|hear)\\b");

    private static final Pattern INTERVIEW_INVITATION = any(
            "propos(er|ons) .{0,30}(entretien|echange|rendez-vous)", "convenir d'un (entretien|echange|rendez-vous|appel)",
            "quelles sont vos disponibilites", "vos disponibilites pour", "reserver un creneau",
            "(schedule|invite you) .{0,30}(call|interview)", "invitation .{0,20}entretien");

    private static final Pattern RECEPTION = any(
            "candidature .{0,20}(a |ont )?(bien )?ete (bien )?(envoyee|transmise|recue|prise en compte|enregistree)",
            "bien recu .{0,30}(candidature|dossier|cv)", "candidature .{0,60}(bien (recue|parvenue?)|est arrivee)",
            "accus(e|ons) .{0,20}reception", "confirmons .{0,20}reception",
            "(merci|remercions) .{0,30}(candidature|postule|interet)", "prise en compte de votre candidature",
            "(received|submitted|thank you for|thanks for) .{0,40}(application|applying)",
            "application .{0,80}(received|submitted)");

    static MailStatus of(String subject, String text) {
        String[] sentences = sentences(subject + "\n" + text);
        // Un refus commence souvent par « Nous avons bien reçu votre candidature » : il passe en premier.
        if (matches(sentences, REJECTION)) {
            return REJECTED;
        }
        if (matches(sentences, INTERVIEW_INVITATION)) {
            return INTERVIEW;
        }
        return matches(sentences, RECEPTION) ? RECEIVED : UNKNOWN;
    }

    private static boolean matches(String[] sentences, Pattern pattern) {
        return Arrays.stream(sentences)
                .anyMatch(sentence -> pattern.matcher(sentence).find() && !CONDITIONAL.matcher(sentence).find());
    }

    private static String[] sentences(String text) {
        // Pas de coupure dans « Node.js » : le point doit être suivi d'une espace ou d'une majuscule.
        return Arrays.stream(text.replace('’', '\'').split("\\n|(?<=[.!?])(?=\\s|\\p{Lu}\\p{Ll})"))
                .map(TextNormalizer::withoutAccents)
                .toArray(String[]::new);
    }

    private static Pattern any(String... expressions) {
        return Pattern.compile(String.join("|", expressions));
    }
}
