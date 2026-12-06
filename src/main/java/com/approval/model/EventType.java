package com.approval.model;

/** Things that can happen to a request. Observers are told about these. */
public enum EventType {
    SUBMITTED,
    FORWARDED,
    APPROVED,
    REJECTED,
    CANCELLED
}
