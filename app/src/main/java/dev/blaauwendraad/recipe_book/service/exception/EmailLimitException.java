package dev.blaauwendraad.recipe_book.service.exception;

/** Sending the email would exceed one of the sending limits. */
public class EmailLimitException extends EmailException {

    public EmailLimitException(String detailMessage) {
        super(detailMessage);
    }
}
