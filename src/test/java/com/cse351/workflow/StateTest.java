package com.cse351.workflow;

import com.cse351.workflow.chain.DepartmentManager;
import com.cse351.workflow.model.ApprovalRecord;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateTest {

    @Test
    void draftCannotBeApproved() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        assertThrows(IllegalStateException.class, () -> r.approve(t.baris));
        assertEquals("DRAFT", r.getStateName());
    }

    @Test
    void approvedRequestCannotBeRejected() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        assertThrows(IllegalStateException.class, () -> s.reject(r.getId(), t.baris, "too late"));
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void rejectNeedsAReason() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        s.submitRequest(r);
        assertThrows(IllegalArgumentException.class, () -> s.reject(r.getId(), t.baris, "  "));
        assertEquals("SUBMITTED", r.getStateName());
        s.reject(r.getId(), t.baris, "not in budget");
        assertEquals("REJECTED", r.getStateName());
    }

    @Test
    void onlyTheRequesterCanCancel() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        s.submitRequest(r);
        assertThrows(IllegalStateException.class, () -> s.cancelRequest(r.getId(), t.baris));
        s.cancelRequest(r.getId(), t.anil);
        assertEquals("CANCELLED", r.getStateName());
        assertTrue(r.isFinished());
        assertNull(r.getCurrentApprover());
    }

    @Test
    void cancelledRequestCannotBeApproved() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        s.submitRequest(r);
        s.cancelRequest(r.getId(), t.anil);
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.baris));
    }

    @Test
    void nobodyCanDecideOnTheirOwnRequest() {
        // safety net in StateRules, even if a chain still contained the requester's level
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.baris, 500, "TRAVEL", true);
        r.setCurrentApprover(new DepartmentManager());   // built by hand, without RequestProcessor
        r.submit();
        assertThrows(IllegalStateException.class, () -> r.approve(t.baris));
        assertThrows(IllegalStateException.class, () -> r.reject(t.baris, "no"));
        assertEquals("SUBMITTED", r.getStateName());
    }

    @Test
    void historyRecordsEveryStep() {
        // regression: a forwarding approval (department manager) must also appear in the history
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 5_000, "EQUIPMENT", true);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        s.approve(r.getId(), t.alpBora);

        List<String> decisions = r.getHistory().stream().map(ApprovalRecord::getDecision).toList();
        assertEquals(List.of("SUBMITTED", "FORWARDED", "APPROVED"), decisions);
        assertEquals(t.baris, r.getHistory().get(1).getApprover());
    }
}
