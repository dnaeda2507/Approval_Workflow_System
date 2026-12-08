package com.cse351.workflow.notification;

import com.cse351.workflow.observer.Notification;

/**
 * Strategy pattern: Strategy.
 * A way of delivering a notification. Every user can choose their channel at runtime;
 * the observers that create notifications do not know which channel is used.
 * Delivery is simulated: the method returns the text that would be sent.
 */
public interface NotificationChannel {

    /** Short name shown in the user interfaces, e.g. "E-mail". */
    String getName();

    /** Delivers the notification and returns what was sent. */
    String deliver(Notification n);
}
