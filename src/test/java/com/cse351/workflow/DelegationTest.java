package com.cse351.workflow;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.EventType;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vekalet: an away manager's approvals are done by a substitute. */
class DelegationTest {

    @Test
    void substituteApprovesWhileTheManagerIsAway() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper);
        ApprovalRequest r = new ExpenseRequest(t.anil, 600, "OFFICE", true);
        s.submitRequest(r);

        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.baris));   // away
        assertEquals(1, s.listPendingFor(t.alper).size());
        assertEquals(0, s.listPendingFor(t.baris).size());
        s.approve(r.getId(), t.alper);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void substituteIsNotifiedInsteadOfTheAwayManager() {
        TestSupport t = new TestSupport();
        t.ctx.getService().startDelegation(t.baris, t.alper);
        t.ctx.getService().submitRequest(new ExpenseRequest(t.anil, 600, "OFFICE", true));
        assertTrue(t.notified(t.alper, EventType.SUBMITTED));
        assertFalse(t.notified(t.baris, EventType.SUBMITTED));
    }

    @Test
    void endingTheDelegationGivesTheRoleBack() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper);
        s.endDelegation(t.baris);
        ApprovalRequest r = new ExpenseRequest(t.anil, 600, "OFFICE", true);
        s.submitRequest(r);
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.alper));   // no longer acting
        s.approve(r.getId(), t.baris);
        assertEquals("APPROVED", r.getStateName());
        assertNull(s.substituteOf(t.baris));
    }

    @Test
    void invalidDelegationsAreRefused() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        assertThrows(IllegalArgumentException.class, () -> s.startDelegation(t.anil, t.alper));   // employee
        assertThrows(IllegalArgumentException.class, () -> s.startDelegation(t.baris, t.anil));   // employee substitute
        assertThrows(IllegalArgumentException.class, () -> s.startDelegation(t.baris, t.baris));  // self
        assertThrows(IllegalStateException.class, () -> s.endDelegation(t.baris));               // not away

        s.startDelegation(t.baris, t.alper);
        assertThrows(IllegalStateException.class, () -> s.startDelegation(t.baris, t.eda));       // already away
        assertThrows(IllegalStateException.class, () -> s.startDelegation(t.eda, t.baris));       // substitute away
        assertThrows(IllegalStateException.class, () -> s.startDelegation(t.alper, t.eda));       // alper is a substitute
    }

    @Test
    void substituteStillCannotApproveTheirOwnRequest() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper);
        ApprovalRequest r = new ExpenseRequest(t.alper, 500, "OFFICE", true);   // GM level removed, DM level stays
        s.submitRequest(r);
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.alper));
        s.endDelegation(t.baris);
        s.approve(r.getId(), t.baris);
        assertEquals("APPROVED", r.getStateName());
    }
}
