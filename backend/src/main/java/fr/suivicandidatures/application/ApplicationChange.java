package fr.suivicandidatures.application;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Une ligne d'historique : jamais modifiée après son écriture. */
@Entity
public class ApplicationChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long applicationId;

    private Instant changedAt;

    @Enumerated(EnumType.STRING)
    private ChangeOrigin origin;

    @Enumerated(EnumType.STRING)
    private ChangedField field;

    private String oldValue;

    private String newValue;

    protected ApplicationChange() {
        // requis par JPA
    }

    public ApplicationChange(Long applicationId, Instant changedAt, ChangeOrigin origin, ChangedField field,
            String oldValue, String newValue) {
        this.applicationId = applicationId;
        this.changedAt = changedAt;
        this.origin = origin;
        this.field = field;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public ChangeOrigin getOrigin() {
        return origin;
    }

    public ChangedField getField() {
        return field;
    }

    public String getOldValue() {
        return oldValue;
    }

    public String getNewValue() {
        return newValue;
    }
}
