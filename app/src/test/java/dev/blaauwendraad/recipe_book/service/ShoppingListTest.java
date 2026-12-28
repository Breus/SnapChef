package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.ShoppingListEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.service.exception.ShoppingListException;
import dev.blaauwendraad.recipe_book.service.model.ShoppingList;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListItem;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListUser;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ShoppingListTest {
    @Inject
    ShoppingListService shoppingListService;

    private Long ownerId;
    private Long memberId;
    private Long strangerId;
    private Long listId;

    @BeforeEach
    void createSharedList() throws ShoppingListException {
        ownerId = createUser("ListOwner", true);
        memberId = createUser("ListMember", true);
        strangerId = createUser("Stranger", true);
        listId = shoppingListService.createShoppingList(ownerId, " Weekend ").id();
        shoppingListService.addMember(ownerId, listId, "listmember");
    }

    @AfterEach
    void deleteUsers() {
        QuarkusTransaction.requiringNew()
                .run(() -> UserAccountEntity.delete("id in ?1", List.of(ownerId, memberId, strangerId)));
    }

    @Test
    void ownerAndMembersSeeTheList() {
        Assertions.assertThat(shoppingListService.getShoppingLists(ownerId))
                .singleElement()
                .satisfies(list -> {
                    Assertions.assertThat(list.name()).isEqualTo("Weekend");
                    Assertions.assertThat(list.owner().username()).isEqualTo("ListOwner");
                    Assertions.assertThat(list.members()).containsExactly(new ShoppingListUser(memberId, "ListMember"));
                });
        Assertions.assertThat(shoppingListService.getShoppingLists(memberId)).hasSize(1);
        Assertions.assertThat(shoppingListService.getShoppingLists(strangerId)).isEmpty();
    }

    @Test
    void membersCanAddEditTickOffAndDeleteItems() throws ShoppingListException {
        ShoppingList list = shoppingListService.addItems(ownerId, listId, List.of("Milk", "Eggs"));
        Long milkId = list.items().get(0).id();
        Long eggsId = list.items().get(1).id();

        shoppingListService.updateItem(memberId, listId, milkId, "Oat milk", null);
        shoppingListService.updateItem(memberId, listId, milkId, null, true);
        shoppingListService.addItems(memberId, listId, List.of("Bread"));
        list = shoppingListService.deleteItem(memberId, listId, eggsId);

        Assertions.assertThat(list.items()).first().isEqualTo(new ShoppingListItem(milkId, "Oat milk", true));
        Assertions.assertThat(descriptionsOf(ownerId)).containsExactly("Oat milk", "Bread");

        shoppingListService.deleteCheckedItems(memberId, listId);

        Assertions.assertThat(descriptionsOf(ownerId)).containsExactly("Bread");
    }

    @Test
    void membersCannotChangeTheListItself() {
        Assertions.assertThatThrownBy(() -> shoppingListService.renameShoppingList(memberId, listId, "Mine"))
                .isInstanceOf(ForbiddenException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.deleteShoppingList(memberId, listId))
                .isInstanceOf(ForbiddenException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.addMember(memberId, listId, "Stranger"))
                .isInstanceOf(ForbiddenException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.removeMember(memberId, listId, strangerId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void othersHaveNoAccess() throws ShoppingListException {
        Long itemId = shoppingListService
                .addItems(ownerId, listId, List.of("Milk"))
                .items()
                .getFirst()
                .id();

        Assertions.assertThatThrownBy(() -> shoppingListService.addItems(strangerId, listId, List.of("Beer")))
                .isInstanceOf(NotFoundException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.updateItem(strangerId, listId, itemId, "Beer", null))
                .isInstanceOf(NotFoundException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.deleteItem(strangerId, listId, itemId))
                .isInstanceOf(NotFoundException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.deleteCheckedItems(strangerId, listId))
                .isInstanceOf(NotFoundException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.deleteShoppingList(strangerId, listId))
                .isInstanceOf(NotFoundException.class);
        Assertions.assertThatThrownBy(() -> shoppingListService.removeMember(strangerId, listId, strangerId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void itemsOfAnotherListCannotBeChanged() throws ShoppingListException {
        Long itemId = shoppingListService
                .addItems(ownerId, listId, List.of("Milk"))
                .items()
                .getFirst()
                .id();
        Long strangersListId =
                shoppingListService.createShoppingList(strangerId, "Party").id();

        Assertions.assertThatThrownBy(
                        () -> shoppingListService.updateItem(strangerId, strangersListId, itemId, "Beer", null))
                .isInstanceOf(ShoppingListException.class);
        shoppingListService.deleteItem(strangerId, strangersListId, itemId);

        Assertions.assertThat(descriptionsOf(ownerId)).containsExactly("Milk");
    }

    @Test
    void accessEndsWhenOwnerRemovesMemberOrMemberLeaves() throws ShoppingListException {
        shoppingListService.removeMember(ownerId, listId, memberId);
        Assertions.assertThat(shoppingListService.getShoppingLists(memberId)).isEmpty();

        shoppingListService.addMember(ownerId, listId, "ListMember");
        shoppingListService.removeMember(memberId, listId, memberId);
        Assertions.assertThat(shoppingListService.getShoppingLists(memberId)).isEmpty();
        Assertions.assertThat(shoppingListService.getShoppingLists(ownerId)).hasSize(1);
    }

    @Test
    void listsAreOnlySharedWithExistingConfirmedOthers() {
        Long unconfirmedId = createUser("Unconfirmed", false);
        try {
            for (String username : List.of("Nobody", "Unconfirmed", "ListOwner")) {
                Assertions.assertThatThrownBy(() -> shoppingListService.addMember(ownerId, listId, username))
                        .isInstanceOf(ShoppingListException.class);
            }
        } finally {
            QuarkusTransaction.requiringNew().run(() -> UserAccountEntity.deleteById(unconfirmedId));
        }
    }

    @Test
    void sharedListWithItemsIsDeletedForEveryone() throws ShoppingListException {
        shoppingListService.addItems(ownerId, listId, List.of("Milk"));

        shoppingListService.deleteShoppingList(ownerId, listId);

        Assertions.assertThat(shoppingListService.getShoppingLists(memberId)).isEmpty();
        Assertions.assertThat(QuarkusTransaction.requiringNew().call(() -> ShoppingListEntity.count("id", listId)))
                .isZero();
    }

    private List<String> descriptionsOf(Long userId) {
        return shoppingListService.getShoppingLists(userId).getFirst().items().stream()
                .map(ShoppingListItem::description)
                .toList();
    }

    private static Long createUser(String username, boolean emailVerified) {
        return QuarkusTransaction.requiringNew().call(() -> {
            UserAccountEntity userAccount = new UserAccountEntity();
            userAccount.username = username;
            userAccount.passwordHash = "hash";
            userAccount.emailAddress = username + "@example.com";
            userAccount.emailVerified = emailVerified;
            userAccount.persist();
            return userAccount.id;
        });
    }
}
