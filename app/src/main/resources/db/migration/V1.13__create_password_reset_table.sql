-- The code a user must enter to choose a new password without knowing the current one
CREATE TABLE password_reset
(
    user_id         BIGINT PRIMARY KEY REFERENCES user_account (id) ON DELETE CASCADE,
    email_address   VARCHAR(100) NOT NULL,
    code_hash       VARCHAR(60)  NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    failed_attempts INT          NOT NULL DEFAULT 0
);
