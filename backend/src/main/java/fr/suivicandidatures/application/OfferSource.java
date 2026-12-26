package fr.suivicandidatures.application;

/** Site ou contact par lequel l'offre a été trouvée. */
public enum OfferSource {
    LINKEDIN("LinkedIn"),
    INDEED("Indeed"),
    WTTJ("Welcome to the Jungle"),
    HELLOWORK("HelloWork"),
    APEC("Apec"),
    FRANCE_TRAVAIL("France Travail"),
    COMPANY_SITE("Site de l'entreprise"),
    REFERRAL("Réseau ou recommandation"),
    OTHER("Autre");

    private final String label;

    OfferSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
