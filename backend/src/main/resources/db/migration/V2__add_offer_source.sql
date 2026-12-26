-- Facultatif : les candidatures déjà enregistrées gardent une origine vide.
ALTER TABLE job_application
    ADD COLUMN source VARCHAR(20)
        CHECK (source IN ('LINKEDIN', 'INDEED', 'WTTJ', 'HELLOWORK', 'APEC',
                          'FRANCE_TRAVAIL', 'COMPANY_SITE', 'REFERRAL', 'OTHER'));
