package dev.blaauwendraad.recipe_book.service.model;

import java.util.List;

/**
 * The shopping list that a user currently uses.
 *
 * @param members the people that the owner invited
 * @param invitations the invitations that the user has not answered yet
 */
public record ShoppingList(
        ShoppingListOwner owner,
        List<ShoppingListMember> members,
        List<ShoppingListItem> items,
        List<ShoppingListInvitation> invitations) {}
