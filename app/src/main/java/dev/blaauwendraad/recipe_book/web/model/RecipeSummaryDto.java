package dev.blaauwendraad.recipe_book.web.model;

import dev.blaauwendraad.recipe_book.service.model.PreparationTime;
import jakarta.annotation.Nullable;
import java.util.List;

public record RecipeSummaryDto(
        Long id,
        String title,
        @Nullable String description,
        Integer numServings,
        PreparationTime preparationTime,
        @Nullable RecipeAuthorDto author,
        List<String> ingredients) {}
