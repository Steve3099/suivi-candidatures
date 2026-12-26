package fr.suivicandidatures.application;

public enum ApplicationStatus {
    TO_SEND("À envoyer"),
    SENT("Envoyée"),
    INTERVIEW("Entretien"),
    OFFER("Offre reçue"),
    REJECTED("Refusée");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
