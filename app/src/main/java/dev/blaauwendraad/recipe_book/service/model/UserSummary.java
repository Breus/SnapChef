package dev.blaauwendraad.recipe_book.service.model;

public record UserSummary(Long id, String username, String emailAddress, boolean emailVerified, boolean isAdmin) {}
