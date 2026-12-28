package dev.blaauwendraad.recipe_book.web.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InviteToShoppingListRequest(
        @NotBlank @Size(max = 50) String username) {}
