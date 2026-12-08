package com.cse351.workflow;

import com.cse351.workflow.app.Ansi;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Leave types, working days and the overlap check (Template Method's validate / buildChain steps). */
class LeaveRulesTest {

    @Test
    void weekendsAreNotCounted() {
        TestSupport t = new TestSupport();
        LocalDate friday = TestSupport.nextMonday().plusDays(4);
        LeaveRequest r = new LeaveRequest(t.anil, friday, friday.plusDays(3), "long weekend");   // Fri..Mon
        assertEquals(2, r.getDays());
    }

    @Test
    void weekendOnlyLeaveIsRefused() {
        TestSupport t = new TestSupport();
        LocalDate saturday = TestSupport.nextMonday().plusDays(5);
        ApprovalRequest r = new LeaveRequest(t.anil, saturday, saturday.plusDays(1), "weekend");
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().submitRequest(r));
    }

    @Test
    void sickLeaveEndsAtHrAndUsesNoBalance() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = t.leave(t.anil, LeaveType.SICK, 10);   // longer than HR's normal 7 days
        s.submitRequest(r);
        assertEquals(14, t.anil.getRemainingLeaveDays());
        s.approve(r.getId(), t.baris);
        assertEquals(Role.HR_MANAGER, r.getCurrentApprover().getRole());
        s.approve(r.getId(), t.eda);
        assertEquals("APPROVED", r.getStateName());                   // GeneralManager not asked
        assertEquals(14, t.anil.getRemainingLeaveDays());
    }

    @Test
    void hrManagersOwnSickLeaveGoesToTheGeneralManager() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = t.leave(t.eda, LeaveType.SICK, 4);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        assertEquals(Role.GENERAL_MANAGER, r.getCurrentApprover().getRole());
        s.approve(r.getId(), t.alper);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void sickLeaveMayStartUpToThreeDaysAgo() {
        TestSupport t = new TestSupport();
        LocalDate today = LocalDate.now();
        ApprovalRequest ok = new LeaveRequest(t.anil, LeaveType.SICK, today.minusDays(3), today.plusDays(3), "flu");
        t.ctx.getService().submitRequest(ok);
        ApprovalRequest tooOld = new LeaveRequest(t.alper, LeaveType.SICK, today.minusDays(4), today.plusDays(3), "flu");
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().submitRequest(tooOld));
    }

    @Test
    void unpaidLeaveUsesNoBalance() {
        TestSupport t = new TestSupport();
        t.ctx.getService().submitRequest(t.leave(t.anil, 14));            // whole balance reserved
        assertEquals(0, t.anil.getRemainingLeaveDays());
        ApprovalRequest unpaid = t.leave(t.anil, LeaveType.UNPAID, 3);
        t.ctx.getService().submitRequest(unpaid);                       // still possible
        assertEquals("SUBMITTED", unpaid.getStateName());
    }

    @Test
    void leaveLongerThanAYearIsRefused() {
        TestSupport t = new TestSupport();
        LocalDate monday = TestSupport.nextMonday();
        ApprovalRequest r = new LeaveRequest(t.anil, LeaveType.UNPAID, monday, monday.plusYears(10), "sabbatical");
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().submitRequest(r));
    }

    @Test
    void overlappingLeaveIsRefused() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        LocalDate monday = TestSupport.nextMonday();
        ApprovalRequest first = new LeaveRequest(t.anil, monday, monday.plusDays(2), "trip");
        s.submitRequest(first);
        ApprovalRequest overlap = new LeaveRequest(t.anil, LeaveType.SICK, monday.plusDays(2), monday.plusDays(3), "flu");
        assertThrows(IllegalArgumentException.class, () -> s.submitRequest(overlap));

        // other people may take the same days
        s.submitRequest(new LeaveRequest(t.eda, monday, monday.plusDays(2), "trip"));

        // once the first leave is cancelled, the days are free again
        s.cancelRequest(first.getId(), t.anil);
        ApprovalRequest again = new LeaveRequest(t.anil, monday.plusDays(2), monday.plusDays(3), "trip");
        s.submitRequest(again);
        assertEquals("SUBMITTED", again.getStateName());
    }

    @Test
    void consoleColorsCanBeSwitchedOff() {
        boolean before = Ansi.isEnabled();
        Ansi.setEnabled(false);
        assertEquals("text", Ansi.red("text"));
        Ansi.setEnabled(true);
        assertTrue(Ansi.red("text").startsWith("\u001B[31m"));
        Ansi.setEnabled(before);
    }
}
