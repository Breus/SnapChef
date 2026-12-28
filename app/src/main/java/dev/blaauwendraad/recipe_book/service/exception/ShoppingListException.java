package dev.blaauwendraad.recipe_book.service.exception;

/** A shopping list cannot be changed in the requested way. */
public class ShoppingListException extends DetailedMessageException {

    public ShoppingListException(String detailMessage) {
        super("Failed to change the shopping list.", detailMessage);
    }
}
