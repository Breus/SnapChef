package dev.blaauwendraad.recipe_book.data.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Someone the owner of a shopping list invited to use it together. */
@Entity
@Table(name = "shopping_list_member")
public class ShoppingListMemberEntity extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @SuppressWarnings("NullAway.Init")
    public Long id;

    @ManyToOne
    @JoinColumn(name = "shopping_list_id", referencedColumnName = "id", nullable = false)
    @SuppressWarnings("NullAway.Init")
    public ShoppingListEntity shoppingList;

    @ManyToOne
    @JoinColumn(name = "user_account_id", referencedColumnName = "id", nullable = false)
    @SuppressWarnings("NullAway.Init")
    public UserAccountEntity user;

    /** Whether the user accepted the invitation. They have no access to the list before that. */
    @Column(nullable = false)
    public boolean accepted;
}
