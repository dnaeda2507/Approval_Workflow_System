package com.cse351.workflow.observer;

import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.RequestEvent;

/**
 * A message for one user, produced by the notifier observers.
 * The CLI prints it, the GUI shows it in the notification panel.
 */
public record Notification(Employee to, RequestEvent event, String text) {

    @Override
    public String toString() {
        return "[notify -> " + to.getName() + "] " + text;
    }
}
