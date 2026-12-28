package dev.blaauwendraad.recipe_book.email;

import dev.blaauwendraad.recipe_book.service.exception.EmailDeliveryException;

public interface EmailSender {

    void send(String recipient, EmailMessage message) throws EmailDeliveryException;
}
