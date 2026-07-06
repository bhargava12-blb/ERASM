package com.erasm.exception;

/**
 * Thrown when an operation is attempted on a ResourceRequest or Allocation while it
 * is in a status that does not permit that operation (e.g. approving a request that
 * was never submitted).
 */
public class InvalidRequestStateException extends RuntimeException {

    public InvalidRequestStateException(String message) {
        super(message);
    }
}
