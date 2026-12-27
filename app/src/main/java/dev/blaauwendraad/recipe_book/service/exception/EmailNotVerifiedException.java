package dev.blaauwendraad.recipe_book.service.exception;

/** The credentials are correct, but the user must confirm their email address before logging in. */
public class EmailNotVerifiedException extends DetailedMessageException {

    public EmailNotVerifiedException(String detailMessage) {
        super("E-mail address not confirmed.", detailMessage);
    }
}
