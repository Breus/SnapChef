package dev.blaauwendraad.recipe_book.service.exception;

/** The email provider did not accept the email. */
public class EmailDeliveryException extends EmailException {

    public EmailDeliveryException(String detailMessage) {
        super(detailMessage);
    }
}
