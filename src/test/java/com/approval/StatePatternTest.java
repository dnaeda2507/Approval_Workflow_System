package com.approval;

import com.approval.chain.DepartmentManager;
import com.approval.chain.FinanceManager;
import com.approval.chain.GeneralManager;
import com.approval.model.Employee;
import com.approval.model.EventType;
import com.approval.model.RequestType;
import com.approval.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** State pattern: the life cycle of a request (works together with the chain, like the demo). */
class StatePatternTest {

    private final Employee ali = new Employee("e1", "Ali", Role.EMPLOYEE, 14);
    private final Employee ayse = new Employee("e2", "Ayse", Role.DEPARTMENT_MANAGER, 14);
    private final Employee mehmet = new Employee("e3", "Mehmet", Role.FINANCE_MANAGER, 14);

    private DepartmentManager dept;

    @BeforeEach
    void setUp() {
        dept = new DepartmentManager();
        dept.setNext(new FinanceManager()).setNext(new GeneralManager());
    }

    /** What RequestProcessor (K2) will do: submit and wait for the first approver. */
    private FakeRequest submitted(RequestType type, double value) {
        FakeRequest r = new FakeRequest(ali, type, value);
        r.submit();
        r.setCurrentApprover(dept);
        return r;
    }

    @Test
    void expenseOf5000TakesTwoApprovals() {                // the demo scenario
        FakeRequest r = submitted(RequestType.EXPENSE, 5_000);

        r.approve(ayse);                                   // department manager is not enough
        assertEquals("In review", r.getStateName());
        assertEquals(EventType.FORWARDED, r.events.get(r.events.size() - 1).getType());

        r.approve(mehmet);                                 // finance manager is enough
        assertEquals("Approved", r.getStateName());
        assertEquals(EventType.APPROVED, r.events.get(r.events.size() - 1).getType());
    }

    @Test
    void oneDayLeaveEndsWithOneApproval() {
        FakeRequest r = submitted(RequestType.LEAVE, 1);
        r.approve(ayse);
        assertEquals("Approved", r.getStateName());
    }

    @Test
    void wrongRoleCannotApproveAndStateDoesNotChange() {
        FakeRequest r = submitted(RequestType.EXPENSE, 5_000);
        assertThrows(IllegalStateException.class, () -> r.approve(mehmet));   // it is Ayse's turn
        assertEquals("Submitted", r.getStateName());
    }

    @Test
    void approvedRequestCannotBeRejected() {
        FakeRequest r = submitted(RequestType.LEAVE, 1);
        r.approve(ayse);
        IllegalStateException ex =
                assertThrows(IllegalStateException.class, () -> r.reject(ayse, "changed my mind"));
        assertEquals("Request already approved", ex.getMessage());
    }

    @Test
    void rejectNeedsAReason() {
        FakeRequest r = submitted(RequestType.EXPENSE, 500);
        assertThrows(IllegalStateException.class, () -> r.reject(ayse, ""));
        r.reject(ayse, "no receipt");
        assertEquals("Rejected", r.getStateName());
    }

    @Test
    void onlyTheRequesterCanCancel() {
        FakeRequest r = submitted(RequestType.EXPENSE, 500);
        assertThrows(IllegalStateException.class, () -> r.cancel(ayse));
        r.cancel(ali);
        assertEquals("Cancelled", r.getStateName());
    }
}
