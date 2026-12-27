package dev.blaauwendraad.recipe_book.data.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** A pending confirmation of an email address. A user has at most one. */
@Entity
@Table(name = "email_confirmation")
public class EmailConfirmationEntity extends PanacheEntityBase {
    @Id
    @Column(name = "user_id")
    @SuppressWarnings("NullAway.Init")
    public Long userId;

    /** The address the code was sent to, which differs from the account's address while that is being changed. */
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
