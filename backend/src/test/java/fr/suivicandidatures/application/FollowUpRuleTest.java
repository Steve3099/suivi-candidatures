package fr.suivicandidatures.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FollowUpRuleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

    @Test
    void isDueOnTheChosenDayAndAfter() {
        assertThat(FollowUpRule.isDue(ApplicationStatus.SENT, TODAY, TODAY)).isTrue();
        assertThat(FollowUpRule.isDue(ApplicationStatus.INTERVIEW, TODAY.minusDays(3), TODAY)).isTrue();
    }

    @Test
    void isNotDueBeforeTheDateOrWithoutDate() {
        assertThat(FollowUpRule.isDue(ApplicationStatus.SENT, TODAY.plusDays(1), TODAY)).isFalse();
        assertThat(FollowUpRule.isDue(ApplicationStatus.SENT, null, TODAY)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(names = {"TO_SEND", "OFFER", "REJECTED"})
    void isNeverDueWhenNoAnswerIsExpected(ApplicationStatus status) {
        assertThat(FollowUpRule.isDue(status, TODAY.minusDays(1), TODAY)).isFalse();
    }
}
