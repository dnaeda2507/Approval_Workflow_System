package com.cse351.workflow.notification;

import com.cse351.workflow.observer.Notification;

/** Strategy pattern: ConcreteStrategy. Simulated SMS: short, at most 70 characters of text. */
public class SmsChannel implements NotificationChannel {

    static final int MAX_LENGTH = 70;

    @Override
    public String getName() { return "SMS"; }

    @Override
    public String deliver(Notification n) {
        String text = n.text();
        if (text.length() > MAX_LENGTH) {
            text = text.substring(0, MAX_LENGTH - 3) + "...";
        }
        return "[SMS -> " + n.to().getName() + "] " + text;
    }

    @Override
    public String toString() { return getName(); }
}
