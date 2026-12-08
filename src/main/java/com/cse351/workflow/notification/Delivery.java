package com.cse351.workflow.notification;

import com.cse351.workflow.observer.Notification;

/** A notification together with the channel it went through and the text that was sent. */
public record Delivery(Notification notification, String channel, String text) {

    @Override
    public String toString() { return text; }
}
