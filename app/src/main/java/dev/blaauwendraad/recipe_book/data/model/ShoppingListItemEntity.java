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
import org.hibernate.annotations.DynamicUpdate;

/** Updates only touch the changed columns, so that two users can tick off and edit the same item. */
@Entity
@DynamicUpdate
@Table(name = "shopping_list_item")
public class ShoppingListItemEntity extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @SuppressWarnings("NullAway.Init")
    public Long id;

    @ManyToOne
    @JoinColumn(name = "shopping_list_id", referencedColumnName = "id", nullable = false)
    @SuppressWarnings("NullAway.Init")
    public ShoppingListEntity shoppingList;

    @Column(length = 200, nullable = false)
    @SuppressWarnings("NullAway.Init")
    public String description;

    @Column(nullable = false)
    public boolean checked;
}
