package dev.blaauwendraad.recipe_book.web.model;

import dev.blaauwendraad.recipe_book.service.model.Language;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRegistrationRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Size(max = 100) @Email String emailAddress,

        @NewPassword String password,

        /* Dutch if absent. */
        @Nullable Language language) {}
