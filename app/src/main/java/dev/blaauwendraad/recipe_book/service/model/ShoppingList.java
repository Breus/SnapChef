package dev.blaauwendraad.recipe_book.service.model;

import java.util.List;

public record ShoppingList(
        Long id, String name, ShoppingListUser owner, List<ShoppingListUser> members, List<ShoppingListItem> items) {}
