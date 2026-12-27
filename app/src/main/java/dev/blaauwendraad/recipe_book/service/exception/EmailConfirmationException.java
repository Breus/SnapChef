package dev.blaauwendraad.recipe_book.service.exception;

/** The provided code does not confirm the email address. */
public class EmailConfirmationException extends DetailedMessageException {

    public EmailConfirmationException(String detailMessage) {
        super("Failed to confirm e-mail address.", detailMessage);
    }
}
