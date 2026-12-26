CREATE TABLE app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE job_application (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    company        VARCHAR(150) NOT NULL,
    position       VARCHAR(150) NOT NULL,
    location       VARCHAR(150),
    offer_url      VARCHAR(1000),
    status         VARCHAR(20)  NOT NULL
        CHECK (status IN ('TO_SEND', 'SENT', 'INTERVIEW', 'OFFER', 'REJECTED')),
    applied_on     DATE,
    follow_up_on   DATE,
    notes          VARCHAR(4000),
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_job_application_user_status ON job_application (user_id, status);
