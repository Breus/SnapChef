package dev.blaauwendraad.recipe_book.web.model;

import jakarta.validation.constraints.NotNull;

public record SetAdminRequest(@NotNull Boolean isAdmin) {}
