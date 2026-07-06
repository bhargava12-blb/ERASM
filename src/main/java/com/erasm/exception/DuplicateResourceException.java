package com.erasm.exception;

/**
 * Thrown when trying to create a resource that must be unique (e.g. an email address
 * or a skill name) but a record with that value already exists.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
