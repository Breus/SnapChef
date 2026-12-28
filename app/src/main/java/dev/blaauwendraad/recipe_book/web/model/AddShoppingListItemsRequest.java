package dev.blaauwendraad.recipe_book.web.model;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** @param checked whether the new items are already ticked off, which they are not by default */
public record AddShoppingListItemsRequest(
        @NotNull @Size(min = 1, max = 300) List<@NotBlank @Size(max = 200) String> descriptions,
        @Nullable Boolean checked) {}
