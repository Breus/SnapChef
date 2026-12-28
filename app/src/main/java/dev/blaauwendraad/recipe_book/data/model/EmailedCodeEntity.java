package dev.blaauwendraad.recipe_book.data.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;

/** A code that was sent to an email address of a user. A user has at most one for each purpose. */
@MappedSuperclass
public abstract class EmailedCodeEntity extends PanacheEntityBase {
    @Id
    @Column(name = "user_id")
    @SuppressWarnings("NullAway.Init")
    public Long userId;

    /** The address the code was sent to, which can differ from the current address of the account. */
    @Column(name = "email_address", length = 100, nullable = false)
    @SuppressWarnings("NullAway.Init")
    public String emailAddress;

    @Column(name = "code_hash", length = 60, nullable = false)
    @SuppressWarnings("NullAway.Init")
    public String codeHash;

    @Column(name = "expires_at", nullable = false)
    @SuppressWarnings("NullAway.Init")
    public Instant expiresAt;

    @Column(name = "failed_attempts", nullable = false)
    public int failedAttempts;
}
