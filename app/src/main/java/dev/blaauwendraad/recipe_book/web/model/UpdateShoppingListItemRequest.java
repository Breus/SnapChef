package dev.blaauwendraad.recipe_book.web.model;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Fields that are absent stay as they are. */
public record UpdateShoppingListItemRequest(
        @Nullable @Size(max = 200) @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        String description,

        @Nullable Boolean checked) {}
