package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.service.exception.ShoppingListException;
import dev.blaauwendraad.recipe_book.service.model.ShoppingList;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListItem;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListMember;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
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
    private Long partnerId;
    private Long strangerId;

    @BeforeEach
    void createUsers() {
        ownerId = createUser("ListOwner", true);
        partnerId = createUser("Partner", true);
        strangerId = createUser("Stranger", true);
    }

    @AfterEach
    void deleteUsers() {
        QuarkusTransaction.requiringNew()
                .run(() -> UserAccountEntity.delete("id in ?1", List.of(ownerId, partnerId, strangerId)));
    }

    @Test
    void everyUserHasTheirOwnList() throws ShoppingListException {
        shoppingListService.addItems(ownerId, List.of(" Milk ", "Eggs"), false);

        Assertions.assertThat(itemsOf(ownerId)).containsExactly("Milk", "Eggs");
        Assertions.assertThat(itemsOf(partnerId)).isEmpty();
    }

    @Test
    void invitedUserHasNoAccessBeforeAccepting() throws ShoppingListException {
        shoppingListService.addItems(ownerId, List.of("Milk"), false);

        ShoppingList list = shoppingListService.invite(ownerId, "partner");

        Assertions.assertThat(list.members()).containsExactly(new ShoppingListMember(partnerId, "Partner", false));
        Assertions.assertThat(itemsOf(partnerId)).isEmpty();
        Assertions.assertThat(shoppingListService.getShoppingList(partnerId).invitations())
                .singleElement()
                .satisfies(invitation ->
                        Assertions.assertThat(invitation.ownerName()).isEqualTo("ListOwner"));
    }

    @Test
    void acceptingCombinesTheLists() throws ShoppingListException {
        shoppingListService.addItems(ownerId, List.of("Milk"), false);
        shoppingListService.addItems(partnerId, List.of("Bread"), false);

        share();

        Assertions.assertThat(itemsOf(ownerId)).containsExactlyInAnyOrder("Milk", "Bread");
        Assertions.assertThat(itemsOf(partnerId)).containsExactlyInAnyOrder("Milk", "Bread");
        Assertions.assertThat(shoppingListService.getShoppingList(partnerId).invitations())
                .isEmpty();
    }

    @Test
    void bothCanAddEditTickOffAndDeleteItems() throws ShoppingListException {
        share();
        ShoppingList list = shoppingListService.addItems(ownerId, List.of("Milk", "Eggs"), false);
        Long milkId = list.items().get(0).id();
        Long eggsId = list.items().get(1).id();

        shoppingListService.updateItem(partnerId, milkId, "Oat milk", null);
        shoppingListService.updateItem(partnerId, milkId, null, true);
        shoppingListService.addItems(partnerId, List.of("Bread"), false);
        shoppingListService.deleteItem(partnerId, eggsId);

        Assertions.assertThat(shoppingListService.getShoppingList(ownerId).items())
                .first()
                .isEqualTo(new ShoppingListItem(milkId, "Oat milk", true));
        Assertions.assertThat(itemsOf(ownerId)).containsExactly("Oat milk", "Bread");

        shoppingListService.deleteCheckedItems(partnerId);

        Assertions.assertThat(itemsOf(ownerId)).containsExactly("Bread");
    }

    @Test
    void emptyingKeepsItemsThatWereAddedLater() throws ShoppingListException {
        share();
        Long lastSeenItemId = shoppingListService
                .addItems(ownerId, List.of("Milk", "Eggs"), true)
                .items()
                .getLast()
                .id();
        shoppingListService.addItems(partnerId, List.of("Bread"), false);
        shoppingListService.addItems(strangerId, List.of("Beer"), false);

        shoppingListService.deleteItemsUpTo(ownerId, lastSeenItemId);
        shoppingListService.deleteItemsUpTo(ownerId, lastSeenItemId);

        Assertions.assertThat(itemsOf(partnerId)).containsExactly("Bread");
        Assertions.assertThat(itemsOf(strangerId)).containsExactly("Beer");
    }

    @Test
    void othersCannotChangeItemsOrAnswerInvitations() throws ShoppingListException {
        Long itemId = shoppingListService
                .addItems(ownerId, List.of("Milk"), false)
                .items()
                .getFirst()
                .id();
        shoppingListService.invite(ownerId, "Partner");
        Long invitationId = invitationOf(partnerId);

        Assertions.assertThatThrownBy(() -> shoppingListService.updateItem(strangerId, itemId, "Beer", null))
                .isInstanceOf(ShoppingListException.class);
        shoppingListService.deleteItem(strangerId, itemId);
        Assertions.assertThatThrownBy(() -> shoppingListService.acceptInvitation(strangerId, invitationId))
                .isInstanceOf(ShoppingListException.class);
        shoppingListService.declineInvitation(strangerId, invitationId);
        shoppingListService.removeMember(strangerId, partnerId);

        Assertions.assertThat(itemsOf(ownerId)).containsExactly("Milk");
        Assertions.assertThat(invitationOf(partnerId)).isEqualTo(invitationId);
    }

    @Test
    void onlyTheOwnerInvitesAndRemovesPeople() throws ShoppingListException {
        share();

        Assertions.assertThatThrownBy(() -> shoppingListService.invite(partnerId, "Stranger"))
                .isInstanceOf(ShoppingListException.class);
        shoppingListService.removeMember(partnerId, ownerId);

        Assertions.assertThat(
                        shoppingListService.getShoppingList(partnerId).owner().userId())
                .isEqualTo(ownerId);
    }

    @Test
    void itemsStayWithTheOwnerWhenSharingEnds() throws ShoppingListException {
        shoppingListService.addItems(ownerId, List.of("Milk"), false);

        share();
        Assertions.assertThat(shoppingListService.leaveSharedList(partnerId).items())
                .isEmpty();
        share();
        shoppingListService.removeMember(ownerId, partnerId);

        Assertions.assertThat(itemsOf(partnerId)).isEmpty();
        Assertions.assertThat(itemsOf(ownerId)).containsExactly("Milk");
    }

    @Test
    void declinedInvitationIsGone() throws ShoppingListException {
        shoppingListService.invite(ownerId, "Partner");

        shoppingListService.declineInvitation(partnerId, invitationOf(partnerId));

        Assertions.assertThat(shoppingListService.getShoppingList(partnerId).invitations())
                .isEmpty();
        Assertions.assertThat(shoppingListService.getShoppingList(ownerId).members())
                .isEmpty();
    }

    @Test
    void usersWhoInviteEachOtherEndUpOnOneList() throws ShoppingListException {
        shoppingListService.invite(partnerId, "ListOwner");

        share();

        Assertions.assertThat(shoppingListService.getShoppingList(ownerId).invitations())
                .isEmpty();
        Assertions.assertThat(
                        shoppingListService.getShoppingList(partnerId).owner().userId())
                .isEqualTo(ownerId);
    }

    @Test
    void ownListMustNotBeInUseByOthersWhenJoiningAnother() throws ShoppingListException {
        share();
        shoppingListService.invite(strangerId, "ListOwner");
        Long invitationId = invitationOf(ownerId);

        Assertions.assertThatThrownBy(() -> shoppingListService.acceptInvitation(ownerId, invitationId))
                .isInstanceOf(ShoppingListException.class);
    }

    @Test
    void joiningAnotherListLeavesTheCurrentOne() throws ShoppingListException {
        share();
        shoppingListService.invite(strangerId, "Partner");

        shoppingListService.acceptInvitation(partnerId, invitationOf(partnerId));

        Assertions.assertThat(
                        shoppingListService.getShoppingList(partnerId).owner().userId())
                .isEqualTo(strangerId);
        Assertions.assertThat(shoppingListService.getShoppingList(ownerId).members())
                .isEmpty();
    }

    @Test
    void suggestsOnlyPeopleWhoCanStillBeInvited() throws ShoppingListException {
        Assertions.assertThat(shoppingListService.suggestInvitees(ownerId, " pART "))
                .containsExactly("Partner");
        Assertions.assertThat(shoppingListService.suggestInvitees(ownerId, "p")).isEmpty();
        Assertions.assertThat(shoppingListService.suggestInvitees(ownerId, "artner"))
                .isEmpty();
        Assertions.assertThat(shoppingListService.suggestInvitees(ownerId, "%%"))
                .isEmpty();
        Assertions.assertThat(shoppingListService.suggestInvitees(ownerId, "ListOwner"))
                .isEmpty();

        share();

        Assertions.assertThat(shoppingListService.suggestInvitees(ownerId, "Partner"))
                .isEmpty();
        Assertions.assertThat(shoppingListService.suggestInvitees(partnerId, "Stranger"))
                .isEmpty();
    }

    @Test
    void onlyExistingConfirmedOthersCanBeInvited() {
        Long unconfirmedId = createUser("Unconfirmed", false);
        try {
            for (String username : List.of("Nobody", "Unconfirmed", "ListOwner")) {
                Assertions.assertThatThrownBy(() -> shoppingListService.invite(ownerId, username))
                        .isInstanceOf(ShoppingListException.class);
            }
        } finally {
            QuarkusTransaction.requiringNew().run(() -> UserAccountEntity.deleteById(unconfirmedId));
        }
    }

    private void share() throws ShoppingListException {
        shoppingListService.invite(ownerId, "Partner");
        shoppingListService.acceptInvitation(partnerId, invitationOf(partnerId));
    }

    private Long invitationOf(Long userId) {
        return shoppingListService
                .getShoppingList(userId)
                .invitations()
                .getFirst()
                .id();
    }

    private List<String> itemsOf(Long userId) {
        return shoppingListService.getShoppingList(userId).items().stream()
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
