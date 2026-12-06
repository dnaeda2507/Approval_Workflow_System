package com.approval.service;

import com.approval.chain.Approver;
import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;
import com.approval.model.RequestType;
import com.approval.observer.RequestObserver;
import com.approval.processor.RequestProcessor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The layer between the console menu and the patterns (no pattern role itself).
 * The menu only calls these methods and prints the result; it knows no business rules.
 *
 * Owners: K1 = approve, reject, listPendingFor.
 *         K2 = submitRequest, cancelRequest, listRequestsOf.
 * Errors are thrown as IllegalStateException; the menu catches and shows them.
 */
public class WorkflowService {

    private final Map<RequestType, RequestProcessor> processors;
    private final RequestRepository repository;
    private final List<RequestObserver> defaultObservers;

    public WorkflowService(RequestRepository repository,
                           Map<RequestType, RequestProcessor> processors,
                           List<RequestObserver> defaultObservers) {
        this.repository = repository;
        this.processors = processors;
        this.defaultObservers = defaultObservers;
    }

    // ===================== K1: approval side =====================

    /** An approver pressed "approve". State and Chain do the work. */
    public void approve(String id, Employee by) {
        find(id).approve(by);
    }

    /** An approver pressed "reject". A reason is required (checked by the state). */
    public void reject(String id, Employee by, String reason) {
        find(id).reject(by, reason);
    }

    /** Open requests that are waiting for this user's role right now. */
    public List<ApprovalRequest> listPendingFor(Employee e) {
        List<ApprovalRequest> pending = new ArrayList<>();
        for (ApprovalRequest r : repository.findAll()) {
            Approver current = r.getCurrentApprover();
            if (!r.isFinished() && current != null && current.canHandle(e)) {
                pending.add(r);
            }
        }
        return pending;
    }

    // ===================== K2: request side =====================

    public void submitRequest(ApprovalRequest r) {
        throw new UnsupportedOperationException("TODO: K2");
    }

    public void cancelRequest(String id, Employee by) {
        throw new UnsupportedOperationException("TODO: K2");
    }

    public List<ApprovalRequest> listRequestsOf(Employee e) {
        throw new UnsupportedOperationException("TODO: K2");
    }

    // ===================== helper =====================

    private ApprovalRequest find(String id) {
        ApprovalRequest r = repository.findById(id);
        if (r == null) {
            throw new IllegalStateException("Request not found: " + id);
        }
        return r;
    }
}
