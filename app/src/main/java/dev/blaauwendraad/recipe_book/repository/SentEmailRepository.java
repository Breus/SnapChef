package dev.blaauwendraad.recipe_book.repository;

import dev.blaauwendraad.recipe_book.data.model.SentEmailEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;

@ApplicationScoped
public class SentEmailRepository implements PanacheRepository<SentEmailEntity> {

    /** Makes other transactions that call this method wait until the current one ends. */
    public void lock() {
        getEntityManager()
                .createNativeQuery("LOCK TABLE sent_email IN EXCLUSIVE MODE")
                .executeUpdate();
    }

    public long countSince(Instant start) {
        return count("sentAt >= ?1", start);
    }

    public long countSince(Instant start, String emailAddress) {
        return count("sentAt >= ?1 and emailAddress = ?2", start, emailAddress);
    }

    public void deleteBefore(Instant end) {
        delete("sentAt < ?1", end);
    }

    public void add(String emailAddress, Instant sentAt) {
        SentEmailEntity sentEmailEntity = new SentEmailEntity();
        sentEmailEntity.emailAddress = emailAddress;
        sentEmailEntity.sentAt = sentAt;
        persist(sentEmailEntity);
    }
}
