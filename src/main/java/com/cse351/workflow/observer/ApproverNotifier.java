package com.cse351.workflow.observer;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.EventType;
import com.cse351.workflow.model.RequestEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Observer pattern: ConcreteObserver.
 * When a request starts waiting for a level (SUBMITTED or FORWARDED), every user
 * with that level's role is told "a request is waiting for your approval".
 *
 * The current approver is already set when these events are sent
 * (RequestProcessor attaches the chain before submit()).
 */
public class ApproverNotifier implements RequestObserver {

    private final List<Employee> employees;
    private final Consumer<Notification> out;

    /** @param employees all users, used to find who has the next approver's role */
    public ApproverNotifier(List<Employee> employees, Consumer<Notification> out) {
        this.employees = employees;
        this.out = out;
    }

    @Override
    public void update(RequestEvent e) {
        if (e.getType() != EventType.SUBMITTED && e.getType() != EventType.FORWARDED) {
            return;
        }
        ApprovalRequest r = e.getRequest();
        Approver next = r.getCurrentApprover();
        if (next == null) {
            return;
        }
        for (Employee candidate : employees) {
            // only people who may really approve now: not the requester, not someone who
            // already approved, not a substitute who is needed again later
            if (next.reasonCannotApprove(r, candidate) == null) {
                out.accept(new Notification(candidate, e,
                        r.getId() + " from " + r.getRequester().getName() + " is waiting for your approval ("
                                + r.getSummary() + ")"));
            }
        }
    }
}
