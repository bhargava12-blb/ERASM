package com.erasm.exception;

/**
 * Thrown when an attempt is made to delete a record that other records still
 * depend on (a foreign key relationship would be violated) - for example
 * deleting a User that has a linked Employee profile, or an Employee that
 * still has allocation records. Gives a specific, actionable message instead
 * of surfacing a raw database constraint error to the API client.
 */
public class ResourceInUseException extends RuntimeException {

    public ResourceInUseException(String message) {
        super(message);
    }
}
