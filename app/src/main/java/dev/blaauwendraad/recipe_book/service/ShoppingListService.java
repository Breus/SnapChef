package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.ShoppingListEntity;
import dev.blaauwendraad.recipe_book.data.model.ShoppingListItemEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.ShoppingListRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.exception.ShoppingListException;
import dev.blaauwendraad.recipe_book.service.model.ShoppingList;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListItem;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListUser;
import jakarta.annotation.Nullable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.util.Comparator;
import java.util.List;

/**
 * Shopping lists. The owner and the members of a list can change its items, only the owner can change the list itself.
 * Lists that a user has no access to are treated as if they do not exist.
 */
@ApplicationScoped
public class ShoppingListService {
    private static final int MAX_LISTS_PER_OWNER = 50;
    private static final int MAX_MEMBERS = 20;
    private static final int MAX_ITEMS = 300;

    private final ShoppingListRepository shoppingListRepository;
    private final UserRepository userRepository;

    @Inject
    public ShoppingListService(ShoppingListRepository shoppingListRepository, UserRepository userRepository) {
        this.shoppingListRepository = shoppingListRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public List<ShoppingList> getShoppingLists(Long userId) {
        return shoppingListRepository.listAccessibleBy(userId).stream()
                .map(this::toShoppingList)
                .toList();
    }

    @Transactional
    public ShoppingList createShoppingList(Long userId, String name) throws ShoppingListException {
        if (shoppingListRepository.count("owner.id", userId) >= MAX_LISTS_PER_OWNER) {
            throw new ShoppingListException("You have too many shopping lists.");
        }
        ShoppingListEntity shoppingList = new ShoppingListEntity();
        shoppingList.name = name.strip();
        shoppingList.owner = userRepository.findById(userId);
        shoppingListRepository.persist(shoppingList);
        return toShoppingList(shoppingList);
    }

    @Transactional
    public ShoppingList renameShoppingList(Long userId, Long shoppingListId, String name) {
        ShoppingListEntity shoppingList = getOwned(userId, shoppingListId);
        shoppingList.name = name.strip();
        return toShoppingList(shoppingList);
    }

    @Transactional
    public void deleteShoppingList(Long userId, Long shoppingListId) {
        shoppingListRepository.delete(getOwned(userId, shoppingListId));
    }

    @Transactional
    public ShoppingList addMember(Long userId, Long shoppingListId, String username) throws ShoppingListException {
        ShoppingListEntity shoppingList = getOwned(userId, shoppingListId);
        UserAccountEntity member = userRepository.findByUsernameIgnoringCase(username.strip());
        if (member == null || !member.emailVerified) {
            throw new ShoppingListException("There is no user with this username.");
        }
        if (member.id.equals(userId)) {
            throw new ShoppingListException("This list is already yours.");
        }
        if (!shoppingList.members.contains(member) && shoppingList.members.size() >= MAX_MEMBERS) {
            throw new ShoppingListException("This list is shared with too many people.");
        }
        shoppingList.members.add(member);
        return toShoppingList(shoppingList);
    }

    /** Stops sharing the list with a member. Members can only remove themselves. */
    @Transactional
    public void removeMember(Long userId, Long shoppingListId, Long memberId) {
        ShoppingListEntity shoppingList =
                memberId.equals(userId) ? getAccessible(userId, shoppingListId) : getOwned(userId, shoppingListId);
        shoppingList.members.removeIf(member -> member.id.equals(memberId));
    }

    @Transactional
    public ShoppingList addItems(Long userId, Long shoppingListId, List<String> descriptions)
            throws ShoppingListException {
        ShoppingListEntity shoppingList = getAccessible(userId, shoppingListId);
        if (shoppingList.items.size() + descriptions.size() > MAX_ITEMS) {
            throw new ShoppingListException("There are too many items on this list.");
        }
        for (String description : descriptions) {
            ShoppingListItemEntity item = new ShoppingListItemEntity();
            item.shoppingList = shoppingList;
            item.description = description.strip();
            item.persist();
            shoppingList.items.add(item);
        }
        return toShoppingList(shoppingList);
    }

    /** Changes what is provided, and leaves the rest of the item as it is. */
    @Transactional
    public ShoppingList updateItem(
            Long userId, Long shoppingListId, Long itemId, @Nullable String description, @Nullable Boolean checked)
            throws ShoppingListException {
        ShoppingListEntity shoppingList = getAccessible(userId, shoppingListId);
        ShoppingListItemEntity item = shoppingList.items.stream()
                .filter(candidate -> candidate.id.equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ShoppingListException("This item is no longer on the list."));
        if (description != null) {
            item.description = description.strip();
        }
        if (checked != null) {
            item.checked = checked;
        }
        return toShoppingList(shoppingList);
    }

    @Transactional
    public ShoppingList deleteItem(Long userId, Long shoppingListId, Long itemId) {
        ShoppingListEntity shoppingList = getAccessible(userId, shoppingListId);
        ShoppingListItemEntity.delete("id = ?1 and shoppingList.id = ?2", itemId, shoppingListId);
        return toShoppingList(shoppingList);
    }

    @Transactional
    public ShoppingList deleteCheckedItems(Long userId, Long shoppingListId) {
        ShoppingListEntity shoppingList = getAccessible(userId, shoppingListId);
        ShoppingListItemEntity.delete("checked and shoppingList.id = ?1", shoppingListId);
        return toShoppingList(shoppingList);
    }

    private ShoppingListEntity getAccessible(Long userId, Long shoppingListId) {
        ShoppingListEntity shoppingList = shoppingListRepository.findAccessibleBy(userId, shoppingListId);
        if (shoppingList == null) {
            throw new NotFoundException("Shopping list not found with id: " + shoppingListId);
        }
        return shoppingList;
    }

    private ShoppingListEntity getOwned(Long userId, Long shoppingListId) {
        ShoppingListEntity shoppingList = getAccessible(userId, shoppingListId);
        if (!shoppingList.owner.id.equals(userId)) {
            throw new ForbiddenException("Only the owner can change this shopping list");
        }
        return shoppingList;
    }

    private ShoppingList toShoppingList(ShoppingListEntity shoppingList) {
        return new ShoppingList(
                shoppingList.id,
                shoppingList.name,
                toShoppingListUser(shoppingList.owner),
                shoppingList.members.stream()
                        .map(this::toShoppingListUser)
                        .sorted(Comparator.comparing(ShoppingListUser::username, String.CASE_INSENSITIVE_ORDER))
                        .toList(),
                shoppingList.items.stream()
                        .map(item -> new ShoppingListItem(item.id, item.description, item.checked))
                        .toList());
    }

    private ShoppingListUser toShoppingListUser(UserAccountEntity user) {
        return new ShoppingListUser(user.id, user.username);
    }
}
