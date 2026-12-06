package com.approval.state;

import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;
import com.approval.model.EventType;
import com.approval.model.RequestEvent;

/**
 * State pattern: ConcreteState (initial state).
 * A draft can only be submitted or cancelled. Nobody can approve or reject it yet.
 */
public class DraftState implements RequestState {

    @Override
    public void submit(ApprovalRequest r) {
        r.setState(new SubmittedState(),
                new RequestEvent(r, EventType.SUBMITTED, r.getRequester(), "Request submitted"));
    }

    @Override
    public void approve(ApprovalRequest r, Employee by) {
        throw new IllegalStateException("Request is still a draft, it must be submitted first");
    }

    @Override
    public void reject(ApprovalRequest r, Employee by, String reason) {
        throw new IllegalStateException("Request is still a draft, it must be submitted first");
    }

    @Override
    public void cancel(ApprovalRequest r, Employee by) {
        StateRules.cancel(r, by);
    }

    @Override
    public String getName() {
        return "Draft";
    }
}
