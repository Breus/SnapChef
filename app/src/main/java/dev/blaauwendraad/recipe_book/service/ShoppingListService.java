package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.ShoppingListEntity;
import dev.blaauwendraad.recipe_book.data.model.ShoppingListItemEntity;
import dev.blaauwendraad.recipe_book.data.model.ShoppingListMemberEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.exception.ShoppingListException;
import dev.blaauwendraad.recipe_book.service.model.ShoppingList;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListInvitation;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListItem;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListMember;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListOwner;
import jakarta.annotation.Nullable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.stream.Stream;

/**
 * The shopping list of a user: their own, or that of someone whose invitation they accepted. Everyone who uses a list
 * can change its items, only the owner can invite and remove others.
 */
@ApplicationScoped
public class ShoppingListService {
    private static final int MAX_MEMBERS = 20;
    private static final int MAX_ITEMS = 300;
    private static final int MIN_SEARCH_LENGTH = 2;
    private static final int MAX_SUGGESTIONS = 5;

    private final UserRepository userRepository;
    private final EntityManager entityManager;

    @Inject
    public ShoppingListService(UserRepository userRepository, EntityManager entityManager) {
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public ShoppingList getShoppingList(Long userId) {
        return toShoppingList(getCurrentList(userId), userId);
    }

    @Transactional
    public ShoppingList addItems(Long userId, List<String> descriptions, boolean checked) throws ShoppingListException {
        ShoppingListEntity shoppingList = getCurrentList(userId);
        if (countItems(shoppingList) + descriptions.size() > MAX_ITEMS) {
            throw new ShoppingListException("There are too many items on the list.");
        }
        for (String description : descriptions) {
            ShoppingListItemEntity item = new ShoppingListItemEntity();
            item.shoppingList = shoppingList;
            item.description = description.strip();
            item.checked = checked;
            item.persist();
        }
        return toShoppingList(shoppingList, userId);
    }

    /** Changes what is provided, and leaves the rest of the item as it is. */
    @Transactional
    public ShoppingList updateItem(Long userId, Long itemId, @Nullable String description, @Nullable Boolean checked)
            throws ShoppingListException {
        ShoppingListEntity shoppingList = getCurrentList(userId);
        ShoppingListItemEntity item = ShoppingListItemEntity.<ShoppingListItemEntity>find(
                        "id = ?1 and shoppingList = ?2", itemId, shoppingList)
                .firstResult();
        if (item == null) {
            throw new ShoppingListException("This item is no longer on the list.");
        }
        if (description != null) {
            item.description = description.strip();
        }
        if (checked != null) {
            item.checked = checked;
        }
        return toShoppingList(shoppingList, userId);
    }

    @Transactional
    public ShoppingList deleteItem(Long userId, Long itemId) {
        ShoppingListEntity shoppingList = getCurrentList(userId);
        ShoppingListItemEntity.delete("id = ?1 and shoppingList = ?2", itemId, shoppingList);
        return toShoppingList(shoppingList, userId);
    }

    /** Deletes the given item and all items that were added before it. */
    @Transactional
    public ShoppingList deleteItemsUpTo(Long userId, Long lastItemId) {
        ShoppingListEntity shoppingList = getCurrentList(userId);
        ShoppingListItemEntity.delete("id <= ?1 and shoppingList = ?2", lastItemId, shoppingList);
        return toShoppingList(shoppingList, userId);
    }

    @Transactional
    public ShoppingList deleteCheckedItems(Long userId) {
        ShoppingListEntity shoppingList = getCurrentList(userId);
        ShoppingListItemEntity.delete("checked and shoppingList = ?1", shoppingList);
        return toShoppingList(shoppingList, userId);
    }

    /** Returns usernames that start with the text, of people the user can still invite. */
    @Transactional
    public List<String> suggestInvitees(Long userId, String text) {
        ShoppingListEntity shoppingList = getCurrentList(userId);
        if (text.strip().length() < MIN_SEARCH_LENGTH || !shoppingList.owner.id.equals(userId)) {
            return List.of();
        }
        List<Long> excludedUserIds = Stream.concat(
                        Stream.of(userId),
                        ShoppingListMemberEntity.<ShoppingListMemberEntity>list("shoppingList", shoppingList).stream()
                                .map(member -> member.user.id))
                .toList();
        return userRepository.findUsernamesStartingWith(text.strip(), excludedUserIds, MAX_SUGGESTIONS);
    }

    @Transactional
    public ShoppingList invite(Long userId, String username) throws ShoppingListException {
        ShoppingListEntity shoppingList = getCurrentList(userId);
        if (!shoppingList.owner.id.equals(userId)) {
            throw new ShoppingListException("Only the owner can invite people.");
        }
        UserAccountEntity invitedUser = userRepository.findByUsernameIgnoringCase(username.strip());
        if (invitedUser == null || !invitedUser.emailVerified) {
            throw new ShoppingListException("There is no user with this username.");
        }
        if (invitedUser.id.equals(userId)) {
            throw new ShoppingListException("This is your own username.");
        }
        if (ShoppingListMemberEntity.count("shoppingList = ?1 and user = ?2", shoppingList, invitedUser) > 0) {
            return toShoppingList(shoppingList, userId);
        }
        if (ShoppingListMemberEntity.count("shoppingList", shoppingList) >= MAX_MEMBERS) {
            throw new ShoppingListException("You share the list with too many people.");
        }
        ShoppingListMemberEntity member = new ShoppingListMemberEntity();
        member.shoppingList = shoppingList;
        member.user = invitedUser;
        member.persist();
        return toShoppingList(shoppingList, userId);
    }

    /** Removes someone from the list of the user, or withdraws their invitation. */
    @Transactional
    public ShoppingList removeMember(Long userId, Long memberId) {
        ShoppingListMemberEntity.delete("shoppingList.owner.id = ?1 and user.id = ?2", userId, memberId);
        return getShoppingList(userId);
    }

    /** Puts the user on the list they are invited to, together with the items of their own list. */
    @Transactional
    public ShoppingList acceptInvitation(Long userId, Long invitationId) throws ShoppingListException {
        ShoppingListEntity ownList = getOwnList(userId);
        ShoppingListMemberEntity invitation = ShoppingListMemberEntity.<ShoppingListMemberEntity>find(
                        "id = ?1 and user.id = ?2", invitationId, userId)
                .firstResult();
        if (invitation == null) {
            throw new ShoppingListException("This invitation is no longer valid.");
        }
        if (ShoppingListMemberEntity.count("shoppingList = ?1 and accepted", ownList) > 0) {
            throw new ShoppingListException("You already share your own list. Stop sharing it first.");
        }
        if (countItems(ownList) + countItems(invitation.shoppingList) > MAX_ITEMS) {
            throw new ShoppingListException("There are too many items on the list.");
        }
        ShoppingListMemberEntity.delete("shoppingList", ownList);
        ShoppingListMemberEntity.delete("user.id = ?1 and accepted", userId);
        ShoppingListItemEntity.update("shoppingList = ?1 where shoppingList = ?2", invitation.shoppingList, ownList);
        invitation.accepted = true;
        return toShoppingList(invitation.shoppingList, userId);
    }

    @Transactional
    public ShoppingList declineInvitation(Long userId, Long invitationId) {
        ShoppingListMemberEntity.delete("id = ?1 and user.id = ?2 and not accepted", invitationId, userId);
        return getShoppingList(userId);
    }

    /** Returns the user to their own list. The items stay on the list they leave. */
    @Transactional
    public ShoppingList leaveSharedList(Long userId) {
        ShoppingListMemberEntity.delete("user.id = ?1 and accepted", userId);
        return getShoppingList(userId);
    }

    private ShoppingListEntity getCurrentList(Long userId) {
        ShoppingListMemberEntity membership = ShoppingListMemberEntity.<ShoppingListMemberEntity>find(
                        "user.id = ?1 and accepted", userId)
                .firstResult();
        return membership == null ? getOwnList(userId) : membership.shoppingList;
    }

    private ShoppingListEntity getOwnList(Long userId) {
        ShoppingListEntity existingList =
                ShoppingListEntity.<ShoppingListEntity>find("owner.id", userId).firstResult();
        if (existingList != null) {
            return existingList;
        }
        // Prevents that two simultaneous first requests of a user both create a list.
        UserAccountEntity owner = entityManager.find(UserAccountEntity.class, userId, LockModeType.PESSIMISTIC_WRITE);
        ShoppingListEntity shoppingList =
                ShoppingListEntity.<ShoppingListEntity>find("owner.id", userId).firstResult();
        if (shoppingList == null) {
            shoppingList = new ShoppingListEntity();
            shoppingList.owner = owner;
            shoppingList.persist();
        }
        return shoppingList;
    }

    private static long countItems(ShoppingListEntity shoppingList) {
        return ShoppingListItemEntity.count("shoppingList", shoppingList);
    }

    private static ShoppingList toShoppingList(ShoppingListEntity shoppingList, Long userId) {
        return new ShoppingList(
                new ShoppingListOwner(shoppingList.owner.id, shoppingList.owner.username),
                ShoppingListMemberEntity.<ShoppingListMemberEntity>list("shoppingList = ?1 order by id", shoppingList)
                        .stream()
                        .map(member -> new ShoppingListMember(member.user.id, member.user.username, member.accepted))
                        .toList(),
                ShoppingListItemEntity.<ShoppingListItemEntity>list("shoppingList = ?1 order by id", shoppingList)
                        .stream()
                        .map(item -> new ShoppingListItem(item.id, item.description, item.checked))
                        .toList(),
                ShoppingListMemberEntity.<ShoppingListMemberEntity>list(
                                "user.id = ?1 and not accepted order by id", userId)
                        .stream()
                        .map(invitation ->
                                new ShoppingListInvitation(invitation.id, invitation.shoppingList.owner.username))
                        .toList());
    }
}
