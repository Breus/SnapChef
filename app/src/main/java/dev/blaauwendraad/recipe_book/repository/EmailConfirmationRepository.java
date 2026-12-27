package dev.blaauwendraad.recipe_book.repository;

import dev.blaauwendraad.recipe_book.data.model.EmailConfirmationEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.annotation.Nullable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;

@ApplicationScoped
public class EmailConfirmationRepository implements PanacheRepositoryBase<EmailConfirmationEntity, Long> {

    /** Locks the confirmation until the transaction ends, so that concurrent attempts are counted one by one. */
    @Nullable
    public EmailConfirmationEntity findByUserIdForUpdate(Long userId) {
        return findById(userId, LockModeType.PESSIMISTIC_WRITE);
    }
}
