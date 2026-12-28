package fr.suivicandidatures.emailimport;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.JobApplicationRequest;
import fr.suivicandidatures.application.JobApplicationResponse;

import org.junit.jupiter.api.Test;

class EmailMatcherTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_13 = LocalDate.of(2026, 12, 13);

    @Test
    void ignoresCaseAccentsPunctuationAndGenderMarkers() {
        assertThat(EmailMatcher.normalize("Développeur Full-Stack (H/F)")).isEqualTo("developpeur full stack");
        assertThat(EmailMatcher.normalize("DEVELOPPEUR full stack F/H/X")).isEqualTo("developpeur full stack");
        assertThat(EmailMatcher.normalize("Développeur C#")).isNotEqualTo(EmailMatcher.normalize("Développeur C++"));
    }

    @Test
    void keepsTheSameFingerprintFromOneVersionToTheNext() {
        assertThat(EmailMatcher.fingerprint(change("Développeur Full-Stack (H/F)", DEC_1)))
                .isEqualTo("8a25c6f00cb3169284872f43ecccb49928beff0bdc298260406e3edce57b3705");
    }

    @Test
    void usesTheSendingDateToTellTwoIdenticalPositionsApart() {
        List<JobApplicationResponse> existing = List.of(application(1L, "Dev", DEC_1), application(2L, "Dev", DEC_13));

        EmailMatcher.Match dated = EmailMatcher.match(change("Dev H/F", DEC_13), existing);
        assertThat(dated.sure()).isTrue();
        assertThat(dated.candidates()).extracting(JobApplicationResponse::id).containsExactly(2L);

        EmailMatcher.Match undated = EmailMatcher.match(change("Dev", null), existing);
        assertThat(undated.sure()).isFalse();
        assertThat(undated.candidates()).hasSize(2);
    }

    @Test
    void asksWhenTheSendingDateDiffers() {
        assertThat(EmailMatcher.match(change("Dev", DEC_13), List.of(application(1L, "Dev", DEC_1))).sure()).isFalse();
        assertThat(EmailMatcher.match(change("Dev", DEC_13), List.of(application(1L, "Dev", null))).sure()).isTrue();
    }

    @Test
    void asksWhenThePositionIsUnknown() {
        List<JobApplicationResponse> existing = List.of(application(1L, "Dev", DEC_1));
        assertThat(EmailMatcher.match(change("Poste à préciser", null), existing).sure()).isFalse();
    }

    @Test
    void createsAnotherApplicationInTheSameCompanyOnlyWithoutDoubt() {
        List<JobApplicationResponse> existing = List.of(application(1L, "Dev", DEC_1));
        assertThat(EmailMatcher.match(sent("Architecte", DEC_13), existing).sure()).isTrue();
        // Envoi du lendemain : peut-être le même poste, écrit autrement par l'entreprise.
        assertThat(EmailMatcher.match(sent("Développeur", DEC_1.plusDays(1)), existing).sure()).isFalse();
        assertThat(EmailMatcher.match(change("Architecte", null), existing).sure()).isFalse();
    }

    @Test
    void toleratesLegalFormsAndCloseDates() {
        EmailMatcher.Match match = EmailMatcher.match(sent("Dev", DEC_1.plusDays(1)),
                List.of(application(1L, "Dev", DEC_1)));
        assertThat(match.sure()).isTrue();
        assertThat(match.candidates()).hasSize(1);
    }

    @Test
    void neverLosesWhatTheUserEntered() {
        JobApplicationResponse current = new JobApplicationResponse(1L, "Acme", "Dev", "Nice", null, null,
                ApplicationStatus.INTERVIEW, DEC_1, null, false, "Mes notes");
        EmailChange email = new EmailChange(1, "ACME", "dev", "Paris", null, ApplicationStatus.SENT, null, DEC_13,
                "Vu par e-mail");

        JobApplicationRequest merged = EmailMerger.merge(current, email);
        assertThat(merged.status()).isEqualTo(ApplicationStatus.INTERVIEW);
        assertThat(merged.location()).isEqualTo("Nice");
        assertThat(merged.appliedOn()).isEqualTo(DEC_1);
        assertThat(merged.notes()).isEqualTo("Mes notes\nVu par e-mail");
        assertThat(EmailMerger.merge(current.with(merged), email).notes()).isEqualTo(merged.notes());
    }

    private static EmailChange change(String position, LocalDate appliedOn) {
        return new EmailChange(1, "ACME", position, null, null, ApplicationStatus.REJECTED, appliedOn, DEC_13, null);
    }

    private static EmailChange sent(String position, LocalDate appliedOn) {
        return new EmailChange(1, "ACME SAS", position, null, null, ApplicationStatus.SENT, appliedOn, appliedOn, null);
    }

    private static JobApplicationResponse application(Long id, String position, LocalDate appliedOn) {
        return new JobApplicationResponse(id, "Acmé", position, null, null, null, ApplicationStatus.SENT, appliedOn,
                null, false, null);
    }
}
