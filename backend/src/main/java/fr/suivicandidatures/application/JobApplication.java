package fr.suivicandidatures.application;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private String company;

    private String position;

    private String location;

    private String offerUrl;

    @Enumerated(EnumType.STRING)
    private OfferSource source;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    private LocalDate appliedOn;

    private LocalDate followUpOn;

    private String notes;

    private Instant createdAt;

    private Instant updatedAt;

    protected JobApplication() {
        // requis par JPA
    }

    public JobApplication(Long userId, JobApplicationRequest request, Instant now) {
        this.userId = userId;
        this.createdAt = now;
        update(request, now);
    }

    public void update(JobApplicationRequest request, Instant now) {
        this.company = request.company().trim();
        this.position = request.position().trim();
        this.location = request.location();
        this.offerUrl = request.offerUrl();
        this.source = request.source();
        this.status = request.status();
        this.appliedOn = request.appliedOn();
        this.followUpOn = request.followUpOn();
        this.notes = request.notes();
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getCompany() {
        return company;
    }

    public String getPosition() {
        return position;
    }

    public String getLocation() {
        return location;
    }

    public String getOfferUrl() {
        return offerUrl;
    }

    public OfferSource getSource() {
        return source;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public LocalDate getAppliedOn() {
        return appliedOn;
    }

    public LocalDate getFollowUpOn() {
        return followUpOn;
    }

    public String getNotes() {
        return notes;
    }
}
