-- Accounts that already exist are treated as confirmed
ALTER TABLE user_account
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE user_account
    ALTER COLUMN email_verified SET DEFAULT FALSE;

-- The code a user must enter to prove that they own an email address
CREATE TABLE email_confirmation
(
    user_id         BIGINT PRIMARY KEY REFERENCES user_account (id) ON DELETE CASCADE,
    email_address   VARCHAR(100) NOT NULL,
    code_hash       VARCHAR(60)  NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    failed_attempts INT          NOT NULL DEFAULT 0
);

-- Emails sent in the current month, used to stay within the sending limits
CREATE TABLE sent_email
(
    id            BIGSERIAL PRIMARY KEY,
    email_address VARCHAR(100) NOT NULL,
    sent_at       TIMESTAMPTZ  NOT NULL
);
CREATE INDEX sent_email_sent_at_idx ON sent_email (sent_at);
