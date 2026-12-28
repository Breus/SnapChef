package dev.blaauwendraad.recipe_book.web.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequestPasswordResetRequest(
        @NotBlank @Size(max = 100) @Email String emailAddress) {}
