package dev.blaauwendraad.recipe_book.repository;

import dev.blaauwendraad.recipe_book.data.model.ShoppingListEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.annotation.Nullable;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class ShoppingListRepository implements PanacheRepository<ShoppingListEntity> {
    private static final String ACCESSIBLE =
            "(owner.id = ?1 or exists (select 1 from ShoppingListEntity shared join shared.members member"
                    + " where shared.id = shoppingList.id and member.id = ?1))";

    /** Returns the lists that the user owns or that are shared with them. */
    public List<ShoppingListEntity> listAccessibleBy(Long userId) {
        return list("from ShoppingListEntity shoppingList where " + ACCESSIBLE + " order by shoppingList.id", userId);
    }

    /** Returns the list, or null if it does not exist or the user has no access to it. */
    @Nullable
    public ShoppingListEntity findAccessibleBy(Long userId, Long shoppingListId) {
        return find(
                        "from ShoppingListEntity shoppingList where " + ACCESSIBLE + " and shoppingList.id = ?2",
                        userId,
                        shoppingListId)
                .firstResult();
    }
}
