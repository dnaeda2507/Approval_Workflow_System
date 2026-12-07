package com.cse351.workflow.model;

import java.time.LocalDateTime;

/** One entry in a request's history: who did what, and when. */
public class ApprovalRecord {
    private final Employee approver;
    private final String decision;
    private final String comment;
    private final LocalDateTime timestamp;

    public ApprovalRecord(Employee approver, String decision, String comment) {
        this.approver = approver;
        this.decision = decision;
        this.comment = comment == null ? "" : comment;
        this.timestamp = LocalDateTime.now();
    }

    public Employee getApprover() { return approver; }
    public String getDecision() { return decision; }
    public String getComment() { return comment; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("%-10s %-42s %s", decision, approver, comment);
    }
}
