package com.approval.observer;

import com.approval.model.RequestEvent;

/**
 * Observer pattern: Observer interface.
 * Every listener (EmployeeNotifier, ApproverNotifier, AuditLogger) implements update().
 * Owner: K3.
 */
public interface RequestObserver {

    /** Called by the request every time something happens to it. */
    void update(RequestEvent e);
}
