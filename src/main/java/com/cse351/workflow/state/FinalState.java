package com.cse351.workflow.state;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;

/**
 * State pattern: common base for the terminal states (Approved, Rejected, Cancelled).
 * Once a request is finished, every action is invalid.
 */
public abstract class FinalState implements RequestState {

    private IllegalStateException finished(ApprovalRequest r) {
        return new IllegalStateException(r.getId() + ": request is already " + getName());
    }

    @Override
    public void submit(ApprovalRequest r) { throw finished(r); }

    @Override
    public void approve(ApprovalRequest r, Employee by) { throw finished(r); }

    @Override
    public void reject(ApprovalRequest r, Employee by, String reason) { throw finished(r); }

    @Override
    public void cancel(ApprovalRequest r, Employee by) { throw finished(r); }
}
