-- Changements venus d'e-mails déjà appliqués : réimporter le même fichier ne duplique rien.
CREATE TABLE imported_email_change (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id        BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    application_id BIGINT      NOT NULL REFERENCES job_application (id) ON DELETE CASCADE,
    fingerprint    VARCHAR(64) NOT NULL,
    UNIQUE (user_id, fingerprint)
);
