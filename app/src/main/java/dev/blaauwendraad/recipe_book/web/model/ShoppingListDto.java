package dev.blaauwendraad.recipe_book.web.model;

import java.util.List;

public record ShoppingListDto(
        Long id,
        String name,
        ShoppingListUserDto owner,
        List<ShoppingListUserDto> members,
        List<ShoppingListItemDto> items) {}
