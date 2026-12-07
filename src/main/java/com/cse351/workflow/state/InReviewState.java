package com.cse351.workflow.state;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;

/**
 * State pattern: ConcreteState. At least one level approved, waiting for a higher level.
 * Allowed: approve, reject, cancel.
 */
public class InReviewState implements RequestState {

    @Override
    public void submit(ApprovalRequest r) {
        throw new IllegalStateException(r.getId() + ": already in review");
    }

    @Override
    public void approve(ApprovalRequest r, Employee by) { StateRules.approve(r, by); }

    @Override
    public void reject(ApprovalRequest r, Employee by, String reason) { StateRules.reject(r, by, reason); }

    @Override
    public void cancel(ApprovalRequest r, Employee by) { StateRules.cancel(r, by); }

    @Override
    public String getName() { return "IN_REVIEW"; }
}
