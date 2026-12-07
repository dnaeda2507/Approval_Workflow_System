package com.cse351.workflow;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.chain.HRManager;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChainOfResponsibilityTest {

    @Test
    void expenseOf5000NeedsDepartmentAndFinanceManager() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 5_000, "EQUIPMENT", true);
        s.submitRequest(r);

        s.approve(r.getId(), t.baris);
        assertEquals("IN_REVIEW", r.getStateName());
        assertEquals(Role.FINANCE_MANAGER, r.getCurrentApprover().getRole());

        s.approve(r.getId(), t.alpBora);
        assertEquals("APPROVED", r.getStateName());   // GeneralManager was never asked
        assertNull(r.getCurrentApprover());
    }

    @Test
    void smallExpenseIsApprovedByDepartmentManagerAlone() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 800, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        t.ctx.getService().approve(r.getId(), t.baris);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void tenDayLeaveGoesUpToGeneralManager() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = t.leave(t.anil, 10);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        assertEquals(Role.HR_MANAGER, r.getCurrentApprover().getRole());
        s.approve(r.getId(), t.eda);
        assertEquals(Role.GENERAL_MANAGER, r.getCurrentApprover().getRole());
        s.approve(r.getId(), t.alper);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void wrongRoleCannotApproveAndNothingChanges() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 800, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        assertThrows(IllegalStateException.class, () -> t.ctx.getService().approve(r.getId(), t.alpBora));
        assertEquals("SUBMITTED", r.getStateName());
        assertEquals(Role.DEPARTMENT_MANAGER, r.getCurrentApprover().getRole());
    }

    @Test
    void leaveChainHasThreeLevelsInTheRightOrder() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = t.leave(t.anil, 1);
        t.ctx.getService().submitRequest(r);
        Approver first = r.getCurrentApprover();
        assertEquals(Role.DEPARTMENT_MANAGER, first.getRole());
        assertEquals(Role.HR_MANAGER, first.getNext().getRole());
        assertEquals(Role.GENERAL_MANAGER, first.getNext().getNext().getRole());
        assertNull(first.getNext().getNext().getNext());
    }

    @Test
    void everyRequestGetsItsOwnChain() {
        TestSupport t = new TestSupport();
        ApprovalRequest a = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        ApprovalRequest b = new ExpenseRequest(t.anil, 200, "TRAVEL", true);
        t.ctx.getService().submitRequest(a);
        t.ctx.getService().submitRequest(b);
        assertNotSame(a.getCurrentApprover(), b.getCurrentApprover());
    }

    @Test
    void managersOwnExpenseSkipsTheirLevel() {
        // regression: the department manager could approve his own expense
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.baris, 900, "TRAVEL", true);
        s.submitRequest(r);
        assertEquals(Role.FINANCE_MANAGER, r.getCurrentApprover().getRole());
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.baris));
        s.approve(r.getId(), t.alpBora);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void hrManagersOwnLeaveSkipsHr() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = t.leave(t.eda, 5);
        t.ctx.getService().submitRequest(r);
        Approver first = r.getCurrentApprover();
        assertEquals(Role.DEPARTMENT_MANAGER, first.getRole());
        assertEquals(Role.GENERAL_MANAGER, first.getNext().getRole());   // HR level removed
    }

    @Test
    void requestNobodyElseCanApproveIsNotAccepted() {
        // the general manager's 10-day leave: HR's limit is 7 days and the GM level is her own
        TestSupport t = new TestSupport();
        ApprovalRequest r = t.leave(t.alper, 10);
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().submitRequest(r));
        assertEquals(14, t.alper.getRemainingLeaveDays());
    }

    @Test
    void generalManagersShortLeaveIsApprovedBelowHer() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = t.leave(t.alper, 5);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        s.approve(r.getId(), t.eda);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void missingLimitDoesNotCrash() {
        // regression: canFinalize used limits.get(type) and could throw NullPointerException
        TestSupport t = new TestSupport();
        ApprovalRequest expense = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        Approver hrAlone = new HRManager();          // HR has no expense limit and no next level
        assertThrows(IllegalStateException.class, () -> hrAlone.handle(expense, t.eda));
    }
}
