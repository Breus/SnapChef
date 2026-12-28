package dev.blaauwendraad.recipe_book.data.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A pending request to choose a new password without knowing the current one. */
@Entity
@Table(name = "password_reset")
public class PasswordResetEntity extends EmailedCodeEntity {}
