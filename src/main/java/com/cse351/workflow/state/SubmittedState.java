package com.cse351.workflow.state;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;

/** State pattern: ConcreteState. Waiting for the first approver. Allowed: approve, reject, cancel. */
public class SubmittedState implements RequestState {

    @Override
    public void submit(ApprovalRequest r) {
        throw new IllegalStateException(r.getId() + ": already submitted");
    }

    @Override
    public void approve(ApprovalRequest r, Employee by) { StateRules.approve(r, by); }

    @Override
    public void reject(ApprovalRequest r, Employee by, String reason) { StateRules.reject(r, by, reason); }

    @Override
    public void cancel(ApprovalRequest r, Employee by) { StateRules.cancel(r, by); }

    @Override
    public String getName() { return "SUBMITTED"; }
}
