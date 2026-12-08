package com.cse351.workflow.observer;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.RequestEvent;

import java.util.function.Consumer;

/** Observer pattern: ConcreteObserver. Tells the requester what happened to their request. */
public class EmployeeNotifier implements RequestObserver {

    private final Consumer<Notification> out;

    /** @param out where notifications go (console in the CLI, notification panel in the GUI) */
    public EmployeeNotifier(Consumer<Notification> out) {
        this.out = out;
    }

    @Override
    public void update(RequestEvent e) {
        ApprovalRequest r = e.getRequest();
        String text = switch (e.getType()) {
            case SUBMITTED -> "Your request " + r.getId() + " was submitted. " + e.getMessage() + ".";
            case FORWARDED -> r.getId() + " was approved by " + e.getActor().getName()
                    + " and moved on. " + e.getMessage() + ".";
            case APPROVED -> "Good news! " + r.getId() + " was approved by " + e.getActor().getName() + ".";
            case REJECTED -> r.getId() + " was rejected by " + e.getActor().getName() + ": " + e.getMessage();
            case CANCELLED -> r.getId() + " was cancelled.";
        };
        out.accept(new Notification(r.getRequester(), e, text));
    }
}
