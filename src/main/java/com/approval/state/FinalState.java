package com.approval.state;

import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;

/**
 * State pattern: abstract ConcreteState for all terminal states.
 * Once a request is Approved, Rejected or Cancelled nothing can change it,
 * so every action throws. The subclasses only have to give their name.
 */
public abstract class FinalState implements RequestState {

    @Override
    public void submit(ApprovalRequest r) {
        throw closed();
    }

    @Override
    public void approve(ApprovalRequest r, Employee by) {
        throw closed();
    }

    @Override
    public void reject(ApprovalRequest r, Employee by, String reason) {
        throw closed();
    }

    @Override
    public void cancel(ApprovalRequest r, Employee by) {
        throw closed();
    }

    private IllegalStateException closed() {
        return new IllegalStateException("Request already " + getName().toLowerCase());
    }
}
