package com.erasm.exception;

/**
 * Thrown for any business rule violation related to allocating an employee to a
 * project - most notably when the employee's total allocation would exceed 100%.
 */
public class AllocationException extends RuntimeException {

    public AllocationException(String message) {
        super(message);
    }
}
