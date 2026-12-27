package dev.blaauwendraad.recipe_book.web.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ConfirmEmailRequest(
        @NotNull @Pattern(regexp = "\\d{6}", message = "The code consists of 6 digits")
        String code) {}
