package dev.blaauwendraad.recipe_book.web.model;

public record UserSummaryDto(
        Long userId, String username, String emailAddress, boolean isEmailConfirmed, boolean isAdmin) {}
