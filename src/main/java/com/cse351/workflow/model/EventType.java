package com.cse351.workflow.model;

/** Events published to observers when a request changes state. */
public enum EventType {
    SUBMITTED,
    FORWARDED,
    APPROVED,
    REJECTED,
    CANCELLED
}
