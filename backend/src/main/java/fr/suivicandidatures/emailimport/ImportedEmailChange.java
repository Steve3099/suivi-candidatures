package fr.suivicandidatures.emailimport;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Trace d'un changement déjà appliqué. */
@Entity
public class ImportedEmailChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private Long applicationId;

    private String fingerprint;

    protected ImportedEmailChange() {
        // requis par JPA
    }

    public ImportedEmailChange(Long userId, Long applicationId, String fingerprint) {
        this.userId = userId;
        this.applicationId = applicationId;
        this.fingerprint = fingerprint;
    }

    public String getFingerprint() {
        return fingerprint;
    }
}
