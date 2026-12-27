package dev.blaauwendraad.recipe_book.data.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "sent_email")
public class SentEmailEntity extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @SuppressWarnings("NullAway.Init")
    public Long id;

    @Column(name = "email_address", length = 100, nullable = false)
    @SuppressWarnings("NullAway.Init")
    public String emailAddress;

    @Column(name = "sent_at", nullable = false)
    @SuppressWarnings("NullAway.Init")
    public Instant sentAt;
}
