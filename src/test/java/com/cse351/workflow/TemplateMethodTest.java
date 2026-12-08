package com.cse351.workflow;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.processor.ExpenseRequestProcessor;
import com.cse351.workflow.model.TravelRequest;
import com.cse351.workflow.processor.LeaveRequestProcessor;
import com.cse351.workflow.processor.TravelRequestProcessor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateMethodTest {

    @Test
    void afterProcessTheRequestWaitsForTheDepartmentManager() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 300, "TRAVEL", true);
        new ExpenseRequestProcessor().process(r);
        assertEquals("SUBMITTED", r.getStateName());
        assertEquals(Role.DEPARTMENT_MANAGER, r.getCurrentApprover().getRole());
    }

    @Test
    void zeroAmountFailsValidation() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 0, "TRAVEL", true);
        assertThrows(IllegalArgumentException.class, () -> new ExpenseRequestProcessor().process(r));
        assertEquals("DRAFT", r.getStateName());   // validate() runs before submit()
    }

    @Test
    void notANumberAmountFailsValidation() {
        // regression: "NaN" / "Infinity" passed the amount check
        TestSupport t = new TestSupport();
        assertThrows(IllegalArgumentException.class,
                () -> new ExpenseRequestProcessor().process(new ExpenseRequest(t.anil, Double.NaN, "TRAVEL", true)));
        assertThrows(IllegalArgumentException.class,
                () -> new ExpenseRequestProcessor().process(new ExpenseRequest(t.anil, Double.POSITIVE_INFINITY, "TRAVEL", true)));
    }

    @Test
    void sameRequestCannotBeSubmittedTwice() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 5_000, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        t.ctx.getService().approve(r.getId(), t.baris);
        assertThrows(IllegalStateException.class, () -> t.ctx.getService().submitRequest(r));
        assertEquals("IN_REVIEW", r.getStateName());
        assertEquals(Role.FINANCE_MANAGER, r.getCurrentApprover().getRole());   // not reset to the start
    }

    @Test
    void expenseWithoutReceiptFailsValidation() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 300, "TRAVEL", false);
        assertThrows(IllegalArgumentException.class, () -> new ExpenseRequestProcessor().process(r));
    }

    @Test
    void leaveLongerThanTheBalanceFailsValidation() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = t.leave(t.anil, 15);   // Anil has 14 days
        assertThrows(IllegalArgumentException.class, () -> new LeaveRequestProcessor().process(r));
    }

    @Test
    void leaveWithReversedDatesFailsValidation() {
        TestSupport t = new TestSupport();
        LocalDate d = LocalDate.now().plusDays(10);
        ApprovalRequest r = new LeaveRequest(t.anil, d, d.minusDays(2), "oops");
        assertThrows(IllegalArgumentException.class, () -> new LeaveRequestProcessor().process(r));
    }

    @Test
    void leaveInThePastFailsValidation() {
        TestSupport t = new TestSupport();
        LocalDate d = LocalDate.now().minusDays(30);
        ApprovalRequest r = new LeaveRequest(t.anil, d, d.plusDays(1), "too late");
        assertThrows(IllegalArgumentException.class, () -> new LeaveRequestProcessor().process(r));
    }

    @Test
    void leaveStartingTodayIsAccepted() {
        TestSupport t = new TestSupport();
        // 4 calendar days always contain at least 2 working days, whatever today is
        ApprovalRequest r = new LeaveRequest(t.anil, LocalDate.now(), LocalDate.now().plusDays(3), "short trip");
        new LeaveRequestProcessor().process(r);
        assertEquals("SUBMITTED", r.getStateName());
    }

    @Test
    void leaveWithoutReasonFailsValidation() {
        TestSupport t = new TestSupport();
        LocalDate d = TestSupport.nextMonday();
        ApprovalRequest r = new LeaveRequest(t.anil, d, d, "   ");
        assertThrows(IllegalArgumentException.class, () -> new LeaveRequestProcessor().process(r));
    }

    @Test
    void enrichHookNormalisesTheCategory() {
        TestSupport t = new TestSupport();
        ExpenseRequest blank = new ExpenseRequest(t.anil, 300, " ", true);
        ExpenseRequest lower = new ExpenseRequest(t.anil, 300, " travel ", true);
        new ExpenseRequestProcessor().process(blank);
        new ExpenseRequestProcessor().process(lower);
        assertEquals("GENERAL", blank.getCategory());
        assertEquals("TRAVEL", lower.getCategory());
    }

    @Test
    void enrichHooksDoNotDependOnTheMachinesLocale() {
        // regression: on a Turkish system "training" and "izmir" got a dotted capital I (U+0130)
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            TestSupport t = new TestSupport();
            ExpenseRequest expense = new ExpenseRequest(t.anil, 300, "training", true);
            new ExpenseRequestProcessor().process(expense);
            LocalDate d = TestSupport.nextMonday();
            TravelRequest trip = new TravelRequest(t.anil, "izmir", d, d.plusDays(1), 1_000, "Visit");
            new TravelRequestProcessor().process(trip);
            assertEquals("TRAINING", expense.getCategory());
            assertEquals("Izmir", trip.getDestination());
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void failedRequestDoesNotUseUpAnId() {
        // regression: ids had gaps (EX-4, EX-6) when a request failed validation
        TestSupport t = new TestSupport();
        ApprovalRequest first = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        ApprovalRequest invalid = new ExpenseRequest(t.anil, 100, "TRAVEL", false);
        ApprovalRequest second = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        t.ctx.getService().submitRequest(first);
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().submitRequest(invalid));
        t.ctx.getService().submitRequest(second);

        int a = Integer.parseInt(first.getId().substring(3));
        int b = Integer.parseInt(second.getId().substring(3));
        assertEquals(a + 1, b);
        assertEquals("(draft)", invalid.getId());
    }

    @Test
    void invalidRequestIsNotStored() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 300, "TRAVEL", false);
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().submitRequest(r));
        assertTrue(t.ctx.getService().listAll().isEmpty());
    }
}
