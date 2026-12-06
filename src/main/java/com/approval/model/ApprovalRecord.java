package com.approval.model;

import java.time.LocalDateTime;

/** One line of a request's history: who decided what, and when. Owner: K1. */
public class ApprovalRecord {

    private final Employee approver;
    private final String decision;   // e.g. "APPROVED", "REJECTED"
    private final String comment;
    private final LocalDateTime timestamp;

    public ApprovalRecord(Employee approver, String decision, String comment) {
        this.approver = approver;
        this.decision = decision;
        this.comment = comment;
        this.timestamp = LocalDateTime.now();
    }

    public Employee getApprover() { return approver; }

    public String getDecision() { return decision; }

    public String getComment() { return comment; }

    public LocalDateTime getTimestamp() { return timestamp; }
}
