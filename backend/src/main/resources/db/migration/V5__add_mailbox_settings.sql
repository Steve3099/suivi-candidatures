-- Boîte mail lue à la demande. Le mot de passe est chiffré par l'API, avec une clé absente de la base.
CREATE TABLE mailbox_settings (
    user_id            BIGINT       PRIMARY KEY REFERENCES app_user (id) ON DELETE CASCADE,
    host               VARCHAR(253) NOT NULL,
    port               INTEGER      NOT NULL CHECK (port BETWEEN 1 AND 65535),
    username           VARCHAR(254) NOT NULL,
    encrypted_password VARCHAR(500) NOT NULL
);
