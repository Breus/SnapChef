package dev.blaauwendraad.recipe_book.web.model;

import java.util.List;

public record ShoppingListDto(
        ShoppingListOwnerDto owner,
        List<ShoppingListMemberDto> members,
        List<ShoppingListItemDto> items,
        List<ShoppingListInvitationDto> invitations) {}
