package dev.blaauwendraad.recipe_book.data.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "shopping_list")
public class ShoppingListEntity extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @SuppressWarnings("NullAway.Init")
    public Long id;

    @Column(length = 100, nullable = false)
    @SuppressWarnings("NullAway.Init")
    public String name;

    @ManyToOne
    @JoinColumn(name = "owner_id", referencedColumnName = "id", nullable = false)
    @SuppressWarnings("NullAway.Init")
    public UserAccountEntity owner;

    /** The users the owner shares the list with. */
    @ManyToMany
    @JoinTable(
            name = "shopping_list_member",
            joinColumns = @JoinColumn(name = "shopping_list_id"),
            inverseJoinColumns = @JoinColumn(name = "user_account_id"))
    @BatchSize(size = 100)
    public Set<UserAccountEntity> members = new HashSet<>();

    @OneToMany(mappedBy = "shoppingList")
    @OrderBy("id ASC")
    @BatchSize(size = 100)
    public List<ShoppingListItemEntity> items = new ArrayList<>();
}
