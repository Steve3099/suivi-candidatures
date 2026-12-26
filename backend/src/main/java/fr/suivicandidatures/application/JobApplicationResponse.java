package fr.suivicandidatures.application;

import java.time.LocalDate;

public record JobApplicationResponse(
        Long id,
        String company,
        String position,
        String location,
        String offerUrl,
        OfferSource source,
        ApplicationStatus status,
        LocalDate appliedOn,
        LocalDate followUpOn,
        boolean followUpDue,
        String notes) {

    static JobApplicationResponse from(JobApplication application, LocalDate today) {
        return new JobApplicationResponse(
                application.getId(),
                application.getCompany(),
                application.getPosition(),
                application.getLocation(),
                application.getOfferUrl(),
                application.getSource(),
                application.getStatus(),
                application.getAppliedOn(),
                application.getFollowUpOn(),
                FollowUpRule.isDue(application.getStatus(), application.getFollowUpOn(), today),
                application.getNotes());
    }

    /** La même candidature avec d'autres valeurs, pour comparer avant d'enregistrer. */
    public JobApplicationResponse with(JobApplicationRequest request) {
        return new JobApplicationResponse(id, request.company(), request.position(), request.location(),
                request.offerUrl(), request.source(), request.status(), request.appliedOn(), request.followUpOn(),
                followUpDue, request.notes());
    }
}
