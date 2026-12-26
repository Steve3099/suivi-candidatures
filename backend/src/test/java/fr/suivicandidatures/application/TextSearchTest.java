package fr.suivicandidatures.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TextSearchTest {

    private final JobApplication application = application("Sophia Antipolis", OfferSource.LINKEDIN);

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "sophia", "SOPHIA-ANTIPOLIS", "societe", "Développeur", "java sophia",
            "antipolis générale", "fullstack", "full stack", "full-stack", "full st", "linkedin", "c#"})
    void findsWordsInAnyFieldAndOrder(String query) {
        assertThat(new TextSearch(query).matches(application)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"paris", "java paris", "c++", "indeed"})
    void requiresEveryWord(String query) {
        assertThat(new TextSearch(query).matches(application)).isFalse();
    }

    @Test
    void acceptsMissingLocationAndSource() {
        assertThat(new TextSearch("java").matches(application(null, null))).isTrue();
        assertThat(new TextSearch("null").matches(application(null, null))).isFalse();
    }

    private static JobApplication application(String location, OfferSource source) {
        return new JobApplication(1L, new JobApplicationRequest("Société Générale", "Developpeur Full-Stack Java / C#",
                location, null, source, ApplicationStatus.SENT, null, null, null), Instant.EPOCH);
    }
}
