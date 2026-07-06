package com.erasm.entity;

/**
 * Represents the approval workflow state of a ResourceRequest, as defined
 * by the project specification:
 *
 * DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED -> ALLOCATED -> COMPLETED
 *                                     \-> REJECTED
 */
public enum RequestStatus {
    DRAFT,
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    ALLOCATED,
    COMPLETED
}
