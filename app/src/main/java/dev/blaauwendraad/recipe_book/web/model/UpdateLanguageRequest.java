package dev.blaauwendraad.recipe_book.web.model;

import dev.blaauwendraad.recipe_book.service.model.Language;
import jakarta.validation.constraints.NotNull;

public record UpdateLanguageRequest(@NotNull Language language) {}
