package fr.suivicandidatures.application;

import java.util.function.Function;

/** Champs suivis par l'historique, avec la façon de lire leur valeur. */
public enum ChangedField {
    /** Ajout de la candidature : pas un vrai champ, donc jamais détecté comme une modification. */
    CREATION(application -> null),
    STATUS(JobApplicationResponse::status),
    APPLIED_ON(JobApplicationResponse::appliedOn),
    FOLLOW_UP_ON(JobApplicationResponse::followUpOn),
    COMPANY(JobApplicationResponse::company),
    POSITION(JobApplicationResponse::position),
    LOCATION(JobApplicationResponse::location),
    SOURCE(JobApplicationResponse::source),
    OFFER_URL(JobApplicationResponse::offerUrl),
    NOTES(JobApplicationResponse::notes);

    private final Function<JobApplicationResponse, Object> reader;

    ChangedField(Function<JobApplicationResponse, Object> reader) {
        this.reader = reader;
    }

    Object read(JobApplicationResponse application) {
        return reader.apply(application);
    }
}
