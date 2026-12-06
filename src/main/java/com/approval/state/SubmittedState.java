package com.approval.state;

import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;

/**
 * State pattern: ConcreteState.
 * The request was submitted and waits for the FIRST approver. It cannot be submitted again.
 */
public class SubmittedState implements RequestState {

    @Override
    public void submit(ApprovalRequest r) {
        throw new IllegalStateException("Request is already submitted");
    }

    @Override
    public void approve(ApprovalRequest r, Employee by) {
        StateRules.approve(r, by);
    }

    @Override
    public void reject(ApprovalRequest r, Employee by, String reason) {
        StateRules.reject(r, by, reason);
    }

    @Override
    public void cancel(ApprovalRequest r, Employee by) {
        StateRules.cancel(r, by);
    }

    @Override
    public String getName() {
        return "Submitted";
    }
}
