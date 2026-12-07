package com.cse351.workflow.state;

import com.cse351.workflow.model.ApprovalRecord;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.EventType;
import com.cse351.workflow.model.RequestEvent;

/** State pattern: ConcreteState. Created but not submitted. Allowed: submit, cancel. */
public class DraftState implements RequestState {

    @Override
    public void submit(ApprovalRequest r) {
        if (r.getCurrentApprover() == null) {
            throw new IllegalStateException(r.getId() + ": no approval chain attached");
        }
        r.assignId();
        Employee requester = r.getRequester();
        String waitingFor = r.getCurrentApprover().getRole().toString();
        r.addRecord(new ApprovalRecord(requester, "SUBMITTED", "Waiting for " + waitingFor));
        r.setState(new SubmittedState(),
                new RequestEvent(r, EventType.SUBMITTED, requester, "Waiting for " + waitingFor));
    }

    @Override
    public void approve(ApprovalRequest r, Employee by) {
        throw new IllegalStateException(r.getId() + ": a draft must be submitted before it can be approved");
    }

    @Override
    public void reject(ApprovalRequest r, Employee by, String reason) {
        throw new IllegalStateException(r.getId() + ": a draft cannot be rejected");
    }

    @Override
    public void cancel(ApprovalRequest r, Employee by) {
        StateRules.cancel(r, by);
    }

    @Override
    public String getName() { return "DRAFT"; }
}
