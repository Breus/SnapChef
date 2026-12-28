package dev.blaauwendraad.recipe_book.email;

/** The content of an email. The text and the HTML say the same; the mail app shows one of them. */
public record EmailMessage(String subject, String text, String html) {}
