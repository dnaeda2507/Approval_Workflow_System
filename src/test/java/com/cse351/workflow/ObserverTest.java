package com.cse351.workflow;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.EventType;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.model.RequestEvent;
import com.cse351.workflow.observer.RequestObserver;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObserverTest {

    @Test
    void firstApproverIsNotifiedWhenTheRequestIsSubmitted() {
        // regression: the chain is attached before submit(), so SUBMITTED knows the first approver
        TestSupport t = new TestSupport();
        t.ctx.getService().submitRequest(new ExpenseRequest(t.anil, 5_000, "EQUIPMENT", true));
        assertTrue(t.notified(t.baris, EventType.SUBMITTED));
        assertTrue(t.notified(t.anil, EventType.SUBMITTED));
        assertFalse(t.notified(t.alpBora, EventType.SUBMITTED));
    }

    @Test
    void nextApproverIsNotifiedWhenForwarded() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 5_000, "EQUIPMENT", true);
        t.ctx.getService().submitRequest(r);
        t.ctx.getService().approve(r.getId(), t.baris);
        assertTrue(t.notified(t.alpBora, EventType.FORWARDED));
        assertFalse(t.notified(t.eda, EventType.FORWARDED));
    }

    @Test
    void requesterIsNeverAskedToApproveTheirOwnRequest() {
        TestSupport t = new TestSupport();
        t.ctx.getService().submitRequest(new ExpenseRequest(t.baris, 900, "TRAVEL", true));
        boolean barisAsked = t.notifications().stream()
                .anyMatch(n -> n.to() == t.baris && n.text().contains("waiting for your approval"));
        assertFalse(barisAsked);
        assertTrue(t.notified(t.alpBora, EventType.SUBMITTED));
    }

    @Test
    void requesterIsNotifiedOnApproval() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 500, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        t.ctx.getService().approve(r.getId(), t.baris);
        assertTrue(t.notified(t.anil, EventType.APPROVED));
    }

    @Test
    void auditLoggerRecordsEveryEvent() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 5_000, "EQUIPMENT", true);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        s.approve(r.getId(), t.alpBora);
        assertEquals(3, t.ctx.getAuditLogger().getEntries().size());   // SUBMITTED, FORWARDED, APPROVED
    }

    @Test
    void detachedObserverReceivesNothing() {
        TestSupport t = new TestSupport();
        List<EventType> received = new ArrayList<>();
        RequestObserver spy = (RequestEvent e) -> received.add(e.getType());
        ApprovalRequest r = new ExpenseRequest(t.anil, 500, "TRAVEL", true);
        r.attach(spy);
        t.ctx.getService().submitRequest(r);
        r.detach(spy);
        t.ctx.getService().approve(r.getId(), t.baris);
        assertEquals(List.of(EventType.SUBMITTED), received);
    }

    @Test
    void leaveDaysAreReservedOnSubmitAndGivenBackOnReject() {
        // regression: remaining leave days were never updated
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = t.leave(t.anil, 5);
        s.submitRequest(r);
        assertEquals(9, t.anil.getRemainingLeaveDays());
        s.reject(r.getId(), t.baris, "busy week");
        assertEquals(14, t.anil.getRemainingLeaveDays());
    }

    @Test
    void approvedLeaveStaysDeducted() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = t.leave(t.anil, 1);
        t.ctx.getService().submitRequest(r);
        t.ctx.getService().approve(r.getId(), t.baris);
        assertEquals(13, t.anil.getRemainingLeaveDays());
    }

    @Test
    void twoPendingLeavesCannotExceedTheBalance() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.submitRequest(t.leave(t.anil, 10));
        assertThrows(IllegalArgumentException.class, () -> s.submitRequest(t.leave(t.anil, 5)));
        assertEquals(4, t.anil.getRemainingLeaveDays());
    }
}
