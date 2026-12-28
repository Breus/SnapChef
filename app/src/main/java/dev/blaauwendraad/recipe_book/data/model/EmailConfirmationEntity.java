package dev.blaauwendraad.recipe_book.data.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A pending confirmation of an email address. */
@Entity
@Table(name = "email_confirmation")
public class EmailConfirmationEntity extends EmailedCodeEntity {}
