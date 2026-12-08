package com.cse351.workflow.notification;

import com.cse351.workflow.observer.Notification;

/** Strategy pattern: ConcreteStrategy. Message shown inside the application (default). */
public class InAppChannel implements NotificationChannel {

    @Override
    public String getName() { return "In-app"; }

    @Override
    public String deliver(Notification n) {
        return "[in-app -> " + n.to().getName() + "] " + n.text();
    }

    @Override
    public String toString() { return getName(); }
}
