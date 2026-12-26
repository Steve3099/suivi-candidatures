-- Une ligne par champ modifié. Les champs changés par un même enregistrement ont la même date.
CREATE TABLE application_change (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id BIGINT       NOT NULL REFERENCES job_application (id) ON DELETE CASCADE,
    changed_at     TIMESTAMPTZ  NOT NULL,
    origin         VARCHAR(20)  NOT NULL CHECK (origin IN ('MANUAL', 'EMAIL')),
    field          VARCHAR(20)  NOT NULL,
    old_value      VARCHAR(1000),
    new_value      VARCHAR(1000)
);

CREATE INDEX idx_application_change_application ON application_change (application_id, changed_at);

-- Pour les candidatures déjà enregistrées, seule la date d'ajout est connue.
INSERT INTO application_change (application_id, changed_at, origin, field)
SELECT id, created_at, 'MANUAL', 'CREATION'
FROM job_application;
