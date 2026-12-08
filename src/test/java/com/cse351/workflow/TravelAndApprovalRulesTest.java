package com.cse351.workflow;

import com.cse351.workflow.factory.RequestForm;
import com.cse351.workflow.factory.TravelRequestFactory;
import com.cse351.workflow.model.ApprovalRecord;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.model.TravelRequest;
import com.cse351.workflow.processor.TravelRequestProcessor;
import com.cse351.workflow.service.RequestRepository;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Travel requests (new family), delegation end dates and "one person approves a request once". */
class TravelAndApprovalRulesTest {

    // ---------------- travel (Abstract Factory: a new family) ----------------

    private ApprovalRequest trip(TestSupport t, double cost) {
        LocalDate monday = TestSupport.nextMonday();
        return t.ctx.createRequest(t.anil, RequestForm.travel(" izmir", monday, monday.plusDays(2), cost, "Customer visit"));
    }

    @Test
    void travelFactoryCreatesTheTravelFamily() {
        TestSupport t = new TestSupport();
        TravelRequestFactory f = new TravelRequestFactory();
        assertTrue(f.createRequest(t.anil, RequestForm.travel("Ankara", LocalDate.now(), LocalDate.now(), 100, "x"))
                instanceof TravelRequest);
        assertTrue(f.createProcessor(new RequestRepository()) instanceof TravelRequestProcessor);
        assertThrows(IllegalArgumentException.class,
                () -> f.createRequest(t.anil, RequestForm.expense(100, "x", true)));
    }

    @Test
    void cheapTripIsApprovedByTheDepartmentManager() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = trip(t, 3_000);
        t.ctx.getService().submitRequest(r);
        assertTrue(r.getId().startsWith("TR-"));
        assertEquals("Izmir", ((TravelRequest) r).getDestination());   // enrich hook
        t.ctx.getService().approve(r.getId(), t.baris);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void expensiveTripGoesUpToTheGeneralManager() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = trip(t, 25_000);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        assertEquals(Role.FINANCE_MANAGER, r.getCurrentApprover().getRole());
        s.approve(r.getId(), t.alpBora);
        assertEquals(Role.GENERAL_MANAGER, r.getCurrentApprover().getRole());
        s.approve(r.getId(), t.alper);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void invalidTripsAreRefused() {
        TestSupport t = new TestSupport();
        LocalDate monday = TestSupport.nextMonday();
        WorkflowService s = t.ctx.getService();
        assertThrows(IllegalArgumentException.class, () -> s.submitRequest(
                t.ctx.createRequest(t.anil, RequestForm.travel(" ", monday, monday, 100, "x"))));       // destination
        assertThrows(IllegalArgumentException.class, () -> s.submitRequest(
                t.ctx.createRequest(t.anil, RequestForm.travel("Rome", monday, monday, 0, "x"))));       // cost
        assertThrows(IllegalArgumentException.class, () -> s.submitRequest(
                t.ctx.createRequest(t.anil, RequestForm.travel("Rome", monday.minusWeeks(2), monday, 100, "x"))));  // past
        assertThrows(IllegalArgumentException.class, () -> s.submitRequest(
                t.ctx.createRequest(t.anil, RequestForm.travel("Rome", monday, monday.plusDays(90), 100, "x"))));   // too long
        assertThrows(IllegalArgumentException.class, () -> s.submitRequest(
                t.ctx.createRequest(t.anil, RequestForm.travel("Rome", monday, monday, 100, ""))));       // purpose
    }

    // ---------------- a trip and a leave of the same person may not share a day ----------------

    @Test
    void tripOnADayOfLeaveIsRefused() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        LocalDate monday = TestSupport.nextMonday();
        ApprovalRequest leave = new LeaveRequest(t.anil, LeaveType.ANNUAL, monday, monday.plusDays(2), "family");
        s.submitRequest(leave);

        ApprovalRequest clash = t.ctx.createRequest(t.anil,
                RequestForm.travel("Rome", monday.plusDays(2), monday.plusDays(4), 3_000, "Fair"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> s.submitRequest(clash));
        assertTrue(e.getMessage().contains(leave.getId()));
        assertTrue(clash.isDraft());                      // nothing after validate() ran

        // the day after the leave is free, and another person may travel on the leave days
        s.submitRequest(t.ctx.createRequest(t.anil,
                RequestForm.travel("Rome", monday.plusDays(3), monday.plusDays(4), 3_000, "Fair")));
        s.submitRequest(t.ctx.createRequest(t.eda,
                RequestForm.travel("Rome", monday, monday.plusDays(2), 3_000, "Fair")));

        // a cancelled leave no longer blocks the trip
        s.cancelRequest(leave.getId(), t.anil);
        s.submitRequest(t.ctx.createRequest(t.anil,
                RequestForm.travel("Rome", monday, monday.plusDays(2), 3_000, "Fair")));
    }

    @Test
    void leaveDuringATripIsRefused() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        LocalDate monday = TestSupport.nextMonday();
        ApprovalRequest trip = t.ctx.createRequest(t.anil,
                RequestForm.travel("Berlin", monday, monday.plusDays(2), 3_000, "Conference"));
        s.submitRequest(trip);

        ApprovalRequest clash = new LeaveRequest(t.anil, LeaveType.SICK, monday.plusDays(1), monday.plusDays(1), "flu");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> s.submitRequest(clash));
        assertTrue(e.getMessage().contains("business trip " + trip.getId()));
        assertEquals(14, t.anil.getRemainingLeaveDays());

        // a rejected trip no longer blocks the leave
        s.reject(trip.getId(), t.baris, "Budget is closed");
        s.submitRequest(new LeaveRequest(t.anil, LeaveType.ANNUAL, monday.plusDays(1), monday.plusDays(1), "rest"));
        assertEquals(13, t.anil.getRemainingLeaveDays());
    }

    // ---------------- delegation end date ----------------

    @Test
    void delegationEndsAutomaticallyAfterItsLastDay() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        LocalDate today = LocalDate.now();
        s.startDelegation(t.baris, t.alper, today.plusDays(2));

        s.setToday(() -> today.plusDays(2));            // last day: still valid
        assertTrue(t.baris.isAway());
        ApprovalRequest r = new ExpenseRequest(t.anil, 500, "OFFICE", true);
        s.submitRequest(r);
        assertEquals(1, s.listPendingFor(t.alper).size());

        s.setToday(() -> today.plusDays(3));            // the day after: over
        assertEquals(0, s.listPendingFor(t.alper).size());
        assertFalse(t.baris.isAway());
        assertTrue(t.alper.getActingRoles().isEmpty());
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.alper));
        s.approve(r.getId(), t.baris);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void delegationEndDateMustNotBeInThePast() {
        TestSupport t = new TestSupport();
        assertThrows(IllegalArgumentException.class,
                () -> t.ctx.getService().startDelegation(t.baris, t.alper, LocalDate.now().minusDays(1)));
        assertFalse(t.baris.isAway());
    }

    @Test
    void delegationWithoutEndDateLastsUntilEnded() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper);
        s.setToday(() -> LocalDate.now().plusYears(1));
        s.updateDelegations();
        assertTrue(t.baris.isAway());
    }

    // ---------------- one person approves a request only once ----------------

    @Test
    void substituteNeededLaterCannotApproveTheLowerLevel() {
        // the general manager stands in for the department manager on a request that will reach him later
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper);
        ApprovalRequest r = new ExpenseRequest(t.anil, 20_000, "HARDWARE", true);
        s.submitRequest(r);
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.alper));
        assertEquals(0, s.listPendingFor(t.alper).size());                       // not offered to him
        assertFalse(t.notified(t.alper, com.cse351.workflow.model.EventType.SUBMITTED));

        s.endDelegation(t.baris);                                                // the request was waiting, not stuck
        s.approve(r.getId(), t.baris);
        s.approve(r.getId(), t.alpBora);
        s.approve(r.getId(), t.alper);
        assertEquals("APPROVED", r.getStateName());
        long distinct = r.getHistory().stream().filter(rec -> !rec.getDecision().equals("SUBMITTED"))
                .map(ApprovalRecord::getApprover).distinct().count();
        assertEquals(3, distinct);
    }

    @Test
    void substituteOutsideTheChainCanApprove() {
        // the finance manager is not in the leave chain, so standing in for the department manager is fine
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alpBora);
        ApprovalRequest r = t.leave(t.anil, 5);
        s.submitRequest(r);
        s.approve(r.getId(), t.alpBora);
        assertEquals(Role.HR_MANAGER, r.getCurrentApprover().getRole());
        s.approve(r.getId(), t.eda);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void ownerApprovesOwnLevelButNotAgainAsSubstitute() {
        // Baris (department manager) stands in for HR: he approves his own level, the HR level waits for Eda
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.eda, t.baris);
        ApprovalRequest r = t.leave(t.anil, 5);
        s.submitRequest(r);
        s.approve(r.getId(), t.baris);
        assertEquals(Role.HR_MANAGER, r.getCurrentApprover().getRole());
        assertThrows(IllegalStateException.class, () -> s.approve(r.getId(), t.baris));   // already approved
        assertEquals(0, s.listPendingFor(t.baris).size());

        s.endDelegation(t.eda);
        s.approve(r.getId(), t.eda);
        assertEquals("APPROVED", r.getStateName());
    }

    @Test
    void substituteMayStillRejectAtTheLevelTheyStandIn() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.startDelegation(t.baris, t.alper);
        ApprovalRequest r = new ExpenseRequest(t.anil, 20_000, "HARDWARE", true);
        s.submitRequest(r);
        s.reject(r.getId(), t.alper, "Not in this year's budget");
        assertEquals("REJECTED", r.getStateName());
    }
}
