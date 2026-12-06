package com.approval.model;

import java.time.LocalDateTime;

/**
 * Observer pattern: the "message" that is sent to observers.
 * It says what happened (type), to which request, and who did it.
 * Owner: K3 (created here only so ApprovalRequest compiles; K3 may extend it).
 */
public class RequestEvent {

    private final ApprovalRequest request;
    private final EventType type;
    private final Employee actor;
    private final String message;
    private final LocalDateTime timestamp;

    public RequestEvent(ApprovalRequest request, EventType type, Employee actor, String message) {
        this.request = request;
        this.type = type;
        this.actor = actor;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    public ApprovalRequest getRequest() { return request; }

    public EventType getType() { return type; }

    public Employee getActor() { return actor; }

    public String getMessage() { return message; }

    public LocalDateTime getTimestamp() { return timestamp; }
}
