package dev.blaauwendraad.recipe_book.web.model;

import dev.blaauwendraad.recipe_book.service.model.Language;

public record UserAccountDto(Long id, String username, String email, Language language) {}
