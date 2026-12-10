package com.cyberheist.exception;

import org.springframework.http.HttpStatus;

/** A consumable-use failure: not owned, or the item cannot be used that way. */
public class ConsumableException extends ApiException {

    public ConsumableException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public static ConsumableException notOwned() {
        return new ConsumableException("Item is not in your inventory");
    }

    public static ConsumableException notConsumable() {
        return new ConsumableException("This item cannot be used");
    }
}
