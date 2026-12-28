package fr.suivicandidatures.mailbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.OfferSource;
import fr.suivicandidatures.emailimport.EmailChange;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Les messages imitent ceux des sites d'emploi, avec des noms fictifs. */
class JobMailAnalyzerTest {

    private static final LocalDate DEC_23 = LocalDate.of(2026, 12, 23);

    @Test
    void readsLinkedInConfirmation() {
        assertThat(change(html("jobs-noreply@linkedin.com", "LinkedIn", "Camille, your application was sent to Exemple Tech", """
                <h2>Your application was sent to Exemple Tech</h2>
                <a class="text-md"> Développeur Backend
                  Java </a>
                <p> Exemple Tech &middot; Paris (Hybrid) </p><p>Applied on December 23, 2026</p>
                <h2>View similar jobs</h2><a>Autre poste</a><p>Autre Société &middot; Lyon</p>""")))
                .isEqualTo(new EmailChange(1, "Exemple Tech", "Développeur Backend Java", "Paris",
                        OfferSource.LINKEDIN, ApplicationStatus.SENT, DEC_23, DEC_23, null));
    }

    @Test
    void readsLinkedInRejectionBehindItsNeutralSubject() {
        assertThat(change(html("jobs-noreply@linkedin.com", "LinkedIn", "Your application to Developer at heart at Exemple Tech", """
                <h2> Your update from Exemple Tech </h2><a> Developer at heart </a>
                <p> Exemple Tech &middot; Lyon, Auvergne-Rhône-Alpes, France </p><p> Applied on Dec 30 </p>""")))
                .isEqualTo(new EmailChange(1, "Exemple Tech", "Developer at heart", "Lyon", OfferSource.LINKEDIN,
                        ApplicationStatus.REJECTED, LocalDate.of(2025, 12, 30), DEC_23, null));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "69003 Lyon | Lyon",
            "Strasbourg (67) | Strasbourg",
            "Lyon, 69 | Lyon",
            "Aix-en-Provence (13) | Aix-en-Provence"})
    void readsIndeedConfirmation(String place, String city) {
        assertThat(change(html("indeedapply@indeed.com", "Indeed Apply", "Candidatures via Indeed : Développeur Java (H/F)", """
                <p>Candidature envoyée</p><h1><a href="#">Développeur Java (H/F)</a></h1>
                <p> <strong> <a href="#">Exemple Tech</a> </strong> - %s </p>
                <p>Les éléments suivants ont été envoyés à Exemple Tech. Bonne chance !</p>""".formatted(place))))
                .isEqualTo(new EmailChange(1, "Exemple Tech", "Développeur Java (H/F)", city, OfferSource.INDEED,
                        ApplicationStatus.SENT, DEC_23, DEC_23, null));
    }

    @Test
    void readsIndeedRejection() {
        EmailChange change = change(html("noreply@indeed.com", "Exemple Tech",
                "Des nouvelles de votre candidature auprès de Exemple Tech",
                "<td><p>Merci d’avoir postulé pour le poste Développeur Java chez Exemple Tech.Malheureusement, Exemple"
                        + " Tech est passé à l’étape suivante et votre candidature n’a pas été retenue.</p></td>"));
        assertThat(change.status()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(change.company()).isEqualTo("Exemple Tech");
        assertThat(change.position()).isEqualTo("Développeur Java");
        assertThat(change.appliedOn()).isNull();
    }

    @Test
    void linksHelloWorkRejectionToItsApplication() {
        List<EmailChange> changes = analyze(
                text("contact@emails.hellowork.com", "Hellowork", "Votre candidature est arrivée chez EXEMPLE TECH", 1,
                        "\"Développeur Java H/F\" pour l'entreprise EXEMPLE TECH."),
                text("r-c-12@reply.hellowork.com", "EXEMPLE TECH", "Merci de votre candidature pour être Développeur Java H/F",
                        1, "Nous avons bien reçu votre candidature."),
                text("r-c-12@reply.hellowork.com", "Cabinet Exemple", "Votre candidature chez Exemple n'est pas retenue",
                        9, "Malheureusement nous ne pourrons pas répondre favorablement cette fois.")).changes();
        assertThat(changes).containsExactly(new EmailChange(1, "EXEMPLE TECH", "Développeur Java H/F", null,
                OfferSource.HELLOWORK, ApplicationStatus.REJECTED, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 9), null));
    }

    @Test
    void readsApecSubjectAndIgnoresCopiedOffer() {
        EmailChange change = change(text("no-reply@apec.fr", "Apec",
                "Candidature sur offre d'emploi N° 123456789W - Exemple Tech - Développeur Java - Angular", 23,
                "Nous ne pouvons donner suite aux profils juniors. Nous vous proposerons un entretien."));
        assertThat(change.company()).isEqualTo("Exemple Tech");
        assertThat(change.position()).isEqualTo("Développeur Java - Angular");
        assertThat(change.status()).isEqualTo(ApplicationStatus.SENT);
    }

    @Test
    void readsBonneBoiteAndFreeWork() {
        List<EmailChange> changes = analyze(
                text("contact@labonneboite.francetravail.fr", "La Bonne Boite", "La Bonne Boite : Votre candidature a été envoyée",
                        23, "Nous avons bien transmis votre candidature à l'entreprise EXEMPLE TECH - Yvelines pour le"
                                + " poste de Développeur / Développeuse web.\nJe serais ravi d'en parler lors d'un entretien."),
                text("jobs@free-work.com", "Free-Work", "Confirmation de votre candidature Développeur Java", 23,
                        "Votre candidature a bien été transmise à AUTRE SOCIETE le 21/12/2026 à 14:22.")).changes();
        assertThat(changes).extracting(EmailChange::company).containsExactly("EXEMPLE TECH", "AUTRE SOCIETE");
        assertThat(changes).extracting(EmailChange::position)
                .containsExactly("Développeur / Développeuse web", "Développeur Java");
        assertThat(changes.getFirst().location()).isEqualTo("Yvelines");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "notification@smartrecruiters.com | Exemple Tech | Merci de votre candidature | Votre candidature au poste de Développeur Java nous est bien parvenue. Si vous n'avez pas de réponse sous 3 semaines, considérez votre candidature non retenue. | SENT | Exemple Tech | Développeur Java",
            "notifications@smartrecruiters.com | Camille Exemple - Exemple Tech | Réponse à votre candidature à l'offre Développeur Java | Nous avons bien reçu votre candidature. Nous ne pouvons malheureusement pas donner une suite favorable. | REJECTED | Exemple Tech | Développeur Java",
            "camille.martin@exemple.teamtailor-mail.com | Camille Martin | Retour suite à votre candidature ! | Merci pour ta candidature au poste de Développeur Node.js chez Exemple. Nous avons décidé de poursuivre le processus avec d'autres candidats. | REJECTED | Exemple | Développeur Node.js",
            "no-reply@hire.lever.co | Exemple Tech | Thank you for your application to Exemple Tech | We received your application for the Java Developer role. If you are not selected for this position, keep an eye on our jobs. | SENT | Exemple Tech | Java Developer",
            "exemple@myworkday.com | noreply | Votre candidature | Processus de gestion : Candidature : Camille EXEMPLE - R12345 Développeur Java le 05/11/2026. Votre candidature n'a pas été retenue. | REJECTED | Exemple | Développeur Java",
            "no-reply@ashbyhq.com | Exemple Tech Hiring Team | Exemple Tech Application Update | Thank you for applying. We will not be moving forward with your application. | REJECTED | Exemple Tech | Poste à préciser",
            "noreply@marvinrecruiter.com | Exemple Tech | Développeur Java - Candidature refusée | Bonjour | REJECTED | Exemple Tech | Développeur Java",
            "no-reply@softy.pro | Exemple Tech | Candidature Développeur Java | Votre candidature nous est bien parvenue. Nous n'allons pas y donner suite. | REJECTED | Exemple Tech | Développeur Java",
            "camille.martin@exemple-tech.fr | Camille Martin | Re: Candidature – Développeur Java | Nous avons bien reçu votre dossier. | SENT | Exemple-tech | Développeur Java"})
    void readsRecruitingSoftwareAndDirectAnswers(String address, String name, String subject, String body, String status,
            String company, String position) {
        EmailChange change = change(text(address, name, subject, 23, body));
        assertThat(change.status()).hasToString(status);
        assertThat(change.company()).isEqualTo(company);
        assertThat(change.position()).isEqualTo(position);
    }

    @Test
    void groupsEmailsOfTheSameApplication() {
        JobMailAnalyzer.Result result = analyze(
                text("jobs-noreply@linkedin.com", "LinkedIn", "Camille, your application was sent to Exemple Tech", 1,
                        "Your application was sent to Exemple Tech\nDéveloppeur Java\nExemple Tech\nParis\nView job"),
                text("no-reply@taleez.com", "EXEMPLE-TECH SAS", "Accusé de réception de votre candidature", 1,
                        "Nous avons bien reçu votre candidature au poste de Développeur Java (H/F)."),
                text("applications@taleez.com", "Exemple Tech", "Votre candidature", 12,
                        "Votre candidature n'a pas été retenue."),
                // Nouvel envoi après le refus : une autre candidature.
                text("no-reply@taleez.com", "Exemple Tech", "Accusé de réception de votre candidature", 20,
                        "Nous avons bien reçu votre candidature au poste de Développeur Java."));
        assertThat(result.changes()).containsExactly(
                new EmailChange(1, "Exemple Tech", "Développeur Java", "Paris", OfferSource.LINKEDIN,
                        ApplicationStatus.REJECTED, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12), null),
                new EmailChange(2, "Exemple Tech", "Développeur Java", null, null, ApplicationStatus.SENT,
                        LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 20), null));
        assertThat(result.subjects()).containsEntry(1, "Votre candidature");
    }

    @Test
    void doesNotGuessWhichApplicationWasRejected() {
        List<EmailChange> changes = analyze(
                text("no-reply@taleez.com", "Exemple Tech", "Merci", 1, "Nous avons bien reçu votre candidature au poste de Développeur Java."),
                text("no-reply@taleez.com", "Exemple Tech", "Merci", 1, "Nous avons bien reçu votre candidature au poste de Chef de projet."),
                text("no-reply@taleez.com", "Exemple Tech", "Votre candidature", 9, "Votre candidature n'a pas été retenue.")).changes();
        assertThat(changes).extracting(EmailChange::position)
                .containsExactly("Développeur Java", "Chef de projet", EmailChange.UNKNOWN_POSITION);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "rh@exemple.fr | Votre candidature | Nous vous proposons un entretien mardi. | Entretien possible",
            "no-reply@taleez.com | Confirmez votre candidature pour Développeur | Cliquez ici | Candidature à finaliser",
            "contact@emails.hellowork.com | Finalisez votre candidature sur le site de Exemple | Bonjour | Candidature à finaliser",
            "no-reply@indeed.com | Nouveau message envoyé par Exemple — Développeur | Bonjour | Message à lire sur Indeed",
            "rh@exemple.fr | Votre candidature | Ce poste est suspendu. | Réponse à lire",
            "noreply@talent-soft.com | Votre candidature - offre 2026-12 – Développeur | Nous avons bien reçu votre candidature. | Entreprise non reconnue"})
    void leavesUnclearEmailsToTheUser(String address, String subject, String body, String reason) {
        JobMailAnalyzer.Result result = analyze(text(address, "", subject, 23, body));
        assertThat(result.changes()).isEmpty();
        assertThat(result.toRead()).singleElement()
                .satisfies(mail -> assertThat(mail.reason()).isEqualTo(reason));
    }

    @Test
    void ignoresOwnEmailsAndQuotedText() {
        assertThat(analyze(text("me@example.com", "Moi", "Candidature Développeur", 23, "Merci de votre candidature")).changes())
                .isEmpty();
        JobMailAnalyzer.Result result = analyze(text("rh@exemple.fr", "Exemple", "Re: Candidature – Développeur", 23,
                "Bien noté.\nLe 20 déc. 2026, Moi a écrit :\nVos disponibilités pour convenir d'un entretien ?"));
        assertThat(result.toRead()).extracting(ScanResponse.MailToRead::reason).containsExactly("Réponse à lire");
    }

    @ParameterizedTest
    @ValueSource(strings = {"jobalerts-noreply@linkedin.com", "x@match.indeed.com", "a@usager.francetravail.fr"})
    void skipsAlerts(String address) {
        assertThat(JobMailFilter.isWorthReading(address, "Votre candidature")).isFalse();
    }

    @Test
    void skipsSuggestionsAndAccountMessages() {
        assertThat(JobMailFilter.isWorthReading("jobs-noreply@linkedin.com", "Camille, apply now to 'Java'")).isFalse();
        assertThat(JobMailFilter.isWorthReading("notifications@smartrecruiters.com", "Your one-time-passcode")).isFalse();
        assertThat(JobMailFilter.isWorthReading("recruiting@jobalerts.exemple.fr", "Votre candidature")).isTrue();
    }

    private static EmailChange change(MailMessage message) {
        List<EmailChange> changes = analyze(message).changes();
        assertThat(changes).hasSize(1);
        return changes.getFirst();
    }

    private static JobMailAnalyzer.Result analyze(MailMessage... messages) {
        return JobMailAnalyzer.analyze(List.of(messages), "me@example.com");
    }

    private static MailMessage html(String address, String name, String subject, String html) {
        return new MailMessage(address, name, subject, MailText.fromHtml(html), DEC_23);
    }

    private static MailMessage text(String address, String name, String subject, int day, String text) {
        return new MailMessage(address, name == null ? "" : name, subject, text, LocalDate.of(2026, 12, day));
    }
}
