package com.cse351.workflow;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.service.Delegation;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Delegation with a first day in the future (planned leave). */
class PlannedDelegationTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Test
    void plannedDelegationChangesNothingBeforeItsFirstDay() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper, TODAY.plusDays(2), TODAY.plusDays(4));
        ApprovalRequest r = new ExpenseRequest(t.anil, 600, "OFFICE", true);
        s.submitRequest(r);

        assertFalse(t.baris.isAway());
        assertTrue(t.alper.getActingRoles().isEmpty());
        assertNull(s.substituteOf(t.baris));
        assertNotNull(s.delegationOf(t.baris));                       // but it is planned
        assertEquals(0, s.listPendingFor(t.alper).size());
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.alper));
        s.approve(r.getId(), t.baris);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void plannedDelegationStartsAndEndsByItself() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper, TODAY.plusDays(2), TODAY.plusDays(4));
        ApprovalRequest r = new ExpenseRequest(t.anil, 600, "OFFICE", true);
        s.submitRequest(r);                                           // waits for Baris

        s.setToday(() -> TODAY.plusDays(2));                          // first day
        assertEquals(1, s.listPendingFor(t.alper).size());
        assertEquals(0, s.listPendingFor(t.baris).size());
        assertTrue(t.baris.isAway());
        assertEquals(Set.of(Role.DEPARTMENT_MANAGER), t.alper.getActingRoles());
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.baris));

        s.setToday(() -> TODAY.plusDays(5));                          // the day after the last day
        assertEquals(0, s.listPendingFor(t.alper).size());
        assertFalse(t.baris.isAway());
        assertTrue(t.alper.getActingRoles().isEmpty());
        assertNull(s.delegationOf(t.baris));
    }

    @Test
    void clockJumpingOverTheWholePeriodLeavesNothingBehind() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper, TODAY.plusDays(1), TODAY.plusDays(2));
        s.setToday(() -> TODAY.plusDays(10));
        s.updateDelegations();
        assertFalse(t.baris.isAway());
        assertTrue(t.alper.getActingRoles().isEmpty());
        assertTrue(s.listDelegations().isEmpty());
    }

    @Test
    void invalidPeriodsAreRejected() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        assertThrows(IllegalArgumentException.class,
                () -> s.startDelegation(t.baris, t.alper, TODAY.minusDays(1), TODAY.plusDays(3)));   // starts in the past
        assertThrows(IllegalArgumentException.class,
                () -> s.startDelegation(t.baris, t.alper, TODAY.plusDays(5), TODAY.plusDays(4)));   // ends before it starts
        assertTrue(s.listDelegations().isEmpty());
    }

    @Test
    void plannedDelegationCanBeCancelledAndOnlyOneIsAllowed() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper, TODAY.plusDays(3), null);
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> s.startDelegation(t.baris, t.eda, TODAY.plusDays(10), TODAY.plusDays(12)));
        assertTrue(e.getMessage().contains("planned"));

        s.endDelegation(t.baris);                                     // cancel the planned one
        assertNull(s.delegationOf(t.baris));
        s.setToday(() -> TODAY.plusDays(3));
        assertFalse(t.baris.isAway());
        assertTrue(t.alper.getActingRoles().isEmpty());
    }

    @Test
    void overlappingPeriodsAreChecked() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper, TODAY.plusDays(5), TODAY.plusDays(7));

        // Alper cannot be away while he is Baris's substitute ...
        assertThrows(IllegalStateException.class,
                () -> s.startDelegation(t.alper, t.eda, TODAY.plusDays(7), TODAY.plusDays(9)));
        // ... and Baris cannot be a substitute while he is away
        assertThrows(IllegalStateException.class,
                () -> s.startDelegation(t.eda, t.baris, TODAY.plusDays(6), null));
        // other days are fine
        assertDoesNotThrow(() -> s.startDelegation(t.alper, t.eda, TODAY.plusDays(8), TODAY.plusDays(9)));
        assertDoesNotThrow(() -> s.startDelegation(t.alpBora, t.baris, TODAY.plusDays(1), TODAY.plusDays(4)));
        assertEquals(3, s.listDelegations().size());
    }

    @Test
    void periodOverlapIncludesOpenEnds() {
        Delegation d = new Delegation(null, null, TODAY.plusDays(5), TODAY.plusDays(7));
        assertTrue(d.overlaps(TODAY.plusDays(7), null));
        assertTrue(d.overlaps(TODAY, TODAY.plusDays(5)));
        assertFalse(d.overlaps(TODAY.plusDays(8), null));
        assertFalse(d.overlaps(TODAY, TODAY.plusDays(4)));
        Delegation open = new Delegation(null, null, TODAY, null);
        assertTrue(open.overlaps(TODAY.plusYears(5), TODAY.plusYears(5)));
        assertTrue(open.hasStartedOn(TODAY));
        assertFalse(open.isExpiredOn(TODAY.plusYears(5)));
    }
}
