package com.cse351.workflow.model;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.observer.RequestObserver;
import com.cse351.workflow.state.DraftState;
import com.cse351.workflow.state.FinalState;
import com.cse351.workflow.state.RequestState;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base class for every request.
 *
 * State pattern:    Context  - submit/approve/reject/cancel are delegated to the current RequestState.
 * Observer pattern: Subject  - keeps the observers and notifies them on every state change.
 * Chain of Resp.:   holds the approver that has to act next (currentApprover).
 */
public abstract class ApprovalRequest {

    private static final AtomicInteger COUNTER = new AtomicInteger(1);

    private String id;   // assigned when the request is submitted (see assignId)
    private final Employee requester;
    private final LocalDateTime createdAt;
    private RequestState state;
    private Approver currentApprover;
    private final List<ApprovalRecord> history = new ArrayList<>();
    private final List<RequestObserver> observers = new ArrayList<>();

    protected ApprovalRequest(Employee requester) {
        this.requester = requester;
        this.createdAt = LocalDateTime.now();
        this.state = new DraftState();
    }

    /**
     * Gives the request its id ("EX-1", "LV-2", "TR-3", one counter for all requests). Called by DraftState
     * when the request is submitted, so requests that fail validation do not leave gaps in the numbers.
     */
    public void assignId() {
        if (id != null) {
            throw new IllegalStateException(id + " already has an id");
        }
        id = getType().getIdPrefix() + "-" + COUNTER.getAndIncrement();
    }

    // ---------- State pattern: the context delegates to the current state ----------

    public void submit() { state.submit(this); }

    public void approve(Employee by) { state.approve(this, by); }

    public void reject(Employee by, String reason) { state.reject(this, by, reason); }

    public void cancel(Employee by) { state.cancel(this, by); }

    /**
     * Changes the state AND notifies the observers, so no state class can forget to notify.
     * Public because the state classes live in another package.
     */
    public void setState(RequestState newState, RequestEvent event) {
        this.state = newState;
        notifyObservers(event);
    }

    public String getStateName() { return state.getName(); }

    /** True while the request has not been submitted yet. */
    public boolean isDraft() { return state instanceof DraftState; }

    /** True for Approved, Rejected and Cancelled. */
    public boolean isFinished() { return state instanceof FinalState; }

    // ---------- Chain of Responsibility: who has to act next ----------

    public void setCurrentApprover(Approver approver) { this.currentApprover = approver; }

    /** null when the request is finished (or still a draft). */
    public Approver getCurrentApprover() { return currentApprover; }

    // ---------- History ----------

    public void addRecord(ApprovalRecord record) { history.add(record); }

    public List<ApprovalRecord> getHistory() { return Collections.unmodifiableList(history); }

    // ---------- Observer pattern: Subject ----------

    public void attach(RequestObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void detach(RequestObserver observer) { observers.remove(observer); }

    public void notifyObservers(RequestEvent event) {
        // copy, so an observer may detach itself while being notified
        for (RequestObserver observer : List.copyOf(observers)) {
            observer.update(event);
        }
    }

    // ---------- Type-specific information ----------

    public abstract RequestType getType();

    /** Value compared with the approvers' limits: days for leave, amount (TL) for expense. */
    public abstract double getApprovalValue();

    /** Short description for the user interfaces. */
    public abstract String getSummary();

    // ---------- Getters ----------

    /** "(draft)" until the request is submitted. */
    public String getId() { return id == null ? "(draft)" : id; }
    public Employee getRequester() { return requester; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        String waiting = currentApprover == null ? "" : "  -> waiting for " + currentApprover.getRole();
        return String.format("%-6s %-8s %-10s %-20s %s%s",
                getId(), getType(), getStateName(), requester.getName(), getSummary(), waiting);
    }
}
