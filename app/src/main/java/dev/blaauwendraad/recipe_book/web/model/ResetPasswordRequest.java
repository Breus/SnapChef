package dev.blaauwendraad.recipe_book.web.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank @Size(max = 100) @Email String emailAddress,

        @NotNull @Pattern(regexp = "\\d{6}", message = "The code consists of 6 digits")
        String code,

        @NewPassword String newPassword) {}
