package com.cse351.workflow.notification;

import com.cse351.workflow.model.Employee;
import com.cse351.workflow.observer.Notification;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every user's inbox ("My notifications"), whatever channel the notification was sent through. */
public class NotificationCenter {

    private final Map<String, List<Notification>> inboxes = new HashMap<>();
    private final Map<String, Integer> readCount = new HashMap<>();

    public void add(Notification n) {
        inboxes.computeIfAbsent(n.to().getId(), id -> new ArrayList<>()).add(n);
    }

    public List<Notification> inboxOf(Employee e) {
        return List.copyOf(inboxes.getOrDefault(e.getId(), List.of()));
    }

    /** Notifications the user has not looked at yet (oldest first). */
    public List<Notification> unreadOf(Employee e) {
        List<Notification> all = inboxOf(e);
        return all.subList(readCount.getOrDefault(e.getId(), 0), all.size());
    }

    public int unreadCount(Employee e) {
        return unreadOf(e).size();
    }

    public void markAllRead(Employee e) {
        readCount.put(e.getId(), inboxOf(e).size());
    }
}
