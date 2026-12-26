package fr.suivicandidatures.application;

import java.util.Map;

public record SummaryResponse(long total, long followUpsDue, Map<ApplicationStatus, Long> byStatus) {
}
