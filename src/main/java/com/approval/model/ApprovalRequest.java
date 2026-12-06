package com.approval.model;

import com.approval.chain.Approver;
import com.approval.observer.RequestObserver;
import com.approval.state.DraftState;
import com.approval.state.FinalState;
import com.approval.state.RequestState;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A request waiting for approval (leave or expense).
 *
 * State pattern: this class is the CONTEXT. It does not know the rules itself;
 *                submit/approve/reject/cancel are forwarded to the current state object.
 * Chain of Responsibility: it remembers who must approve next (currentApprover).
 * Observer pattern: it is the SUBJECT; setState() tells all observers about the change.
 */
public abstract class ApprovalRequest {

    private final String id;
    private final Employee requester;
    private final LocalDateTime createdAt;
    private RequestState state;
    private Approver currentApprover;
    private final List<ApprovalRecord> history = new ArrayList<>();
    private final List<RequestObserver> observers = new ArrayList<>();

    protected ApprovalRequest(String id, Employee requester) {
        this.id = id;
        this.requester = requester;
        this.createdAt = LocalDateTime.now();
        this.state = new DraftState();   // every request starts as a draft
    }

    // ---------- State pattern: actions are forwarded to the current state ----------

    public void submit() { state.submit(this); }

    public void approve(Employee by) { state.approve(this, by); }

    public void reject(Employee by, String reason) { state.reject(this, by, reason); }

    public void cancel(Employee by) { state.cancel(this, by); }

    /**
     * Changes the state AND tells the observers, in one place.
     * This way no state class can forget to send a notification.
     * (public because the state classes live in another package.)
     */
    public void setState(RequestState s, RequestEvent e) {
        this.state = s;
        notifyObservers(e);
    }

    public String getStateName() { return state.getName(); }

    /** True when the request is Approved, Rejected or Cancelled (nothing can change it any more). */
    public boolean isFinished() { return state instanceof FinalState; }

    // ---------- Chain of Responsibility: who must approve now ----------

    /** public because the processor and the state classes live in other packages. */
    public void setCurrentApprover(Approver a) { this.currentApprover = a; }

    public Approver getCurrentApprover() { return currentApprover; }

    // ---------- History ----------

    public void addRecord(ApprovalRecord r) { history.add(r); }

    public List<ApprovalRecord> getHistory() { return history; }

    // ---------- Observer pattern (K3 fills these three) ----------

    public void attach(RequestObserver o) {
        throw new UnsupportedOperationException("TODO: K3");
    }

    public void detach(RequestObserver o) {
        throw new UnsupportedOperationException("TODO: K3");
    }

    public void notifyObservers(RequestEvent e) {
        throw new UnsupportedOperationException("TODO: K3");
    }

    // ---------- Getters ----------

    public String getId() { return id; }

    public Employee getRequester() { return requester; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    // ---------- Filled in by LeaveRequest / ExpenseRequest (K2) ----------

    public abstract RequestType getType();

    /** Value compared with the approver limits: amount for expense, days for leave. */
    public abstract double getApprovalValue();
}
