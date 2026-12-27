package dev.blaauwendraad.recipe_book.email;

import dev.blaauwendraad.recipe_book.service.exception.EmailDeliveryException;

public interface EmailSender {

    void send(String recipient, String subject, String text) throws EmailDeliveryException;
}
