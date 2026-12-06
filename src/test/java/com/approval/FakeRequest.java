package com.approval;

import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;
import com.approval.model.RequestEvent;
import com.approval.model.RequestType;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double for ApprovalRequest.
 * LeaveRequest / ExpenseRequest (K2) and the real notifyObservers (K3) may not exist yet,
 * so this fake provides a type, a value, and records the events instead of notifying observers.
 */
class FakeRequest extends ApprovalRequest {

    private final RequestType type;
    private final double value;
    final List<RequestEvent> events = new ArrayList<>();

    FakeRequest(Employee requester, RequestType type, double value) {
        super("test-1", requester);
        this.type = type;
        this.value = value;
    }

    @Override
    public RequestType getType() { return type; }

    @Override
    public double getApprovalValue() { return value; }

    @Override
    public void notifyObservers(RequestEvent e) {
        events.add(e);
    }
}
