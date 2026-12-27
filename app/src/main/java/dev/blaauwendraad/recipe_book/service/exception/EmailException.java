package dev.blaauwendraad.recipe_book.service.exception;

/** An email could not be sent. */
public abstract class EmailException extends DetailedMessageException {

    protected EmailException(String detailMessage) {
        super("Failed to send e-mail.", detailMessage);
    }
}
