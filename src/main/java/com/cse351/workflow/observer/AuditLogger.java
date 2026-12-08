package com.cse351.workflow.observer;

import com.cse351.workflow.model.RequestEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Observer pattern: ConcreteObserver. Keeps an audit trail of every event of every request. */
public class AuditLogger implements RequestObserver {

    private final List<String> entries = new ArrayList<>();

    @Override
    public void update(RequestEvent e) {
        entries.add(e.toString());
    }

    public List<String> getEntries() {
        return Collections.unmodifiableList(entries);
    }
}
