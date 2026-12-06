package com.approval.state;

import com.approval.chain.Approver;
import com.approval.model.ApprovalRecord;
import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;
import com.approval.model.EventType;
import com.approval.model.RequestEvent;

/**
 * Small helper shared by DraftState, SubmittedState and InReviewState.
 * It holds the rules that are the same in every "open" state, so they are written only once.
 * (Not a pattern class. Package-private on purpose.)
 */
final class StateRules {

    private StateRules() { }

    /** Only the person who created the request may cancel it. */
    static void requireRequester(ApprovalRequest r, Employee by) {
        if (!r.getRequester().equals(by)) {
            throw new IllegalStateException("Only the requester can cancel this request");
        }
    }

    /** A rejection must always have a reason. */
    static void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalStateException("A reason is required to reject a request");
        }
    }

    /**
     * An approver pressed "approve" on an open request.
     * CHAIN decides who is next, STATE decides what the new status is:
     *   chain returns null  -> Approved
     *   chain returns next  -> stay in review, now waiting for "next" (FORWARDED)
     */
    static void approve(ApprovalRequest r, Employee by) {
        Approver current = currentApproverOf(r);
        Approver next = current.handle(r, by);          // throws if the user has the wrong role
        r.addRecord(new ApprovalRecord(by, "APPROVED", ""));
        if (next == null) {
            r.setState(new ApprovedState(),
                    new RequestEvent(r, EventType.APPROVED, by, "Request approved"));
        } else {
            r.setCurrentApprover(next);
            r.setState(new InReviewState(),
                    new RequestEvent(r, EventType.FORWARDED, by,
                            "Forwarded to " + next.getRole()));
        }
    }

    /** An approver pressed "reject" on an open request. */
    static void reject(ApprovalRequest r, Employee by, String reason) {
        requireReason(reason);
        Approver current = currentApproverOf(r);
        if (!current.canHandle(by)) {
            throw new IllegalStateException("Only " + current.getRole() + " can reject at this level");
        }
        r.addRecord(new ApprovalRecord(by, "REJECTED", reason));
        r.setState(new RejectedState(),
                new RequestEvent(r, EventType.REJECTED, by, "Rejected: " + reason));
    }

    /** The requester cancels their own open request. */
    static void cancel(ApprovalRequest r, Employee by) {
        requireRequester(r, by);
        r.addRecord(new ApprovalRecord(by, "CANCELLED", ""));
        r.setState(new CancelledState(),
                new RequestEvent(r, EventType.CANCELLED, by, "Cancelled by requester"));
    }

    private static Approver currentApproverOf(ApprovalRequest r) {
        Approver current = r.getCurrentApprover();
        if (current == null) {
            throw new IllegalStateException("No approver is assigned to this request");
        }
        return current;
    }
}
