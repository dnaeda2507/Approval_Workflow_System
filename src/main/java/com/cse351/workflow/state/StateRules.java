package com.cse351.workflow.state;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.model.ApprovalRecord;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.EventType;
import com.cse351.workflow.model.RequestEvent;

/**
 * Package-private helper: the transitions shared by SubmittedState and InReviewState
 * (and cancel for DraftState), so they are written only once.
 *
 * Chain of Responsibility decides WHO acts next; this class decides WHAT the new state is.
 */
final class StateRules {

    private StateRules() { }

    static void approve(ApprovalRequest r, Employee by) {
        Approver current = r.getCurrentApprover();
        // own request, wrong role, already approved, or needed again later -> IllegalStateException
        current.checkMayApprove(r, by);
        // Chain of Responsibility: throws if 'by' has the wrong role, returns null if this level is enough
        Approver next = current.handle(r, by);

        if (next == null) {
            r.addRecord(new ApprovalRecord(by, "APPROVED", "Final approval"));
            r.setCurrentApprover(null);
            r.setState(new ApprovedState(),
                    new RequestEvent(r, EventType.APPROVED, by, "Approved by " + by.getName()));
        } else {
            r.addRecord(new ApprovalRecord(by, "FORWARDED", "Approved, sent to " + next.getRole()));
            // set the next approver BEFORE the event, so observers see who is next
            r.setCurrentApprover(next);
            r.setState(new InReviewState(),
                    new RequestEvent(r, EventType.FORWARDED, by, "Now waiting for " + next.getRole()));
        }
    }

    static void reject(ApprovalRequest r, Employee by, String reason) {
        rejectSelfDecision(r, by, "reject");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required to reject a request");
        }
        r.getCurrentApprover().checkCanHandle(r, by);
        r.addRecord(new ApprovalRecord(by, "REJECTED", reason));
        r.setCurrentApprover(null);
        r.setState(new RejectedState(),
                new RequestEvent(r, EventType.REJECTED, by, reason));
    }

    /**
     * Nobody decides on their own request. RequestProcessor already removes the requester's
     * level from the chain; this check is the safety net (the requester may cancel instead).
     */
    private static void rejectSelfDecision(ApprovalRequest r, Employee by, String action) {
        if (by.getId().equals(r.getRequester().getId())) {
            throw new IllegalStateException("You cannot " + action + " your own request " + r.getId());
        }
    }

    static void cancel(ApprovalRequest r, Employee by) {
        if (!by.getId().equals(r.getRequester().getId())) {
            throw new IllegalStateException("Only the requester (" + r.getRequester().getName()
                    + ") can cancel " + r.getId());
        }
        r.addRecord(new ApprovalRecord(by, "CANCELLED", "Cancelled by requester"));
        r.setCurrentApprover(null);
        r.setState(new CancelledState(),
                new RequestEvent(r, EventType.CANCELLED, by, "Cancelled by requester"));
    }
}
