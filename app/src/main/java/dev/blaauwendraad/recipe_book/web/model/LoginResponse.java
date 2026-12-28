package dev.blaauwendraad.recipe_book.web.model;

import dev.blaauwendraad.recipe_book.service.model.Language;

public record LoginResponse(
        Long userId,
        String username,
        String emailAddress,
        String accessToken,
        Long expiresInSeconds,
        String refreshToken,
        Long refreshExpiresInSeconds,
        Language language) {}
