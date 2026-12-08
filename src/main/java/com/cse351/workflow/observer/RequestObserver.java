package com.cse351.workflow.observer;

import com.cse351.workflow.model.RequestEvent;

/** Observer pattern: Observer interface. */
public interface RequestObserver {
    void update(RequestEvent event);
}
