package com.cse351.workflow.model;

import java.time.LocalDateTime;

/** Data passed to observers when something happens to a request (Observer pattern). */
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

    @Override
    public String toString() {
        return String.format("[%s] %s %s by %s - %s",
                timestamp.withNano(0), request.getId(), type, actor.getName(), message);
    }
}
