package com.cse351.workflow;

import com.cse351.workflow.factory.ExpenseRequestFactory;
import com.cse351.workflow.factory.LeaveRequestFactory;
import com.cse351.workflow.factory.RequestForm;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.processor.ExpenseRequestProcessor;
import com.cse351.workflow.processor.LeaveRequestProcessor;
import com.cse351.workflow.service.RequestRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbstractFactoryTest {

    @Test
    void leaveFactoryCreatesTheLeaveFamily() {
        TestSupport t = new TestSupport();
        LeaveRequestFactory f = new LeaveRequestFactory();
        LocalDate monday = TestSupport.nextMonday();
        ApprovalRequest r = f.createRequest(t.anil, RequestForm.leave(LeaveType.SICK, monday, monday, "flu"));
        assertTrue(r instanceof LeaveRequest);
        assertEquals(LeaveType.SICK, ((LeaveRequest) r).getLeaveType());
        assertTrue(f.createProcessor(new RequestRepository()) instanceof LeaveRequestProcessor);
        assertEquals(RequestType.LEAVE, f.getType());
    }

    @Test
    void expenseFactoryCreatesTheExpenseFamily() {
        TestSupport t = new TestSupport();
        ExpenseRequestFactory f = new ExpenseRequestFactory();
        ApprovalRequest r = f.createRequest(t.anil, RequestForm.expense(250, "travel", true));
        assertTrue(r instanceof ExpenseRequest);
        assertEquals(250.0, ((ExpenseRequest) r).getAmount());
        assertTrue(f.createProcessor(new RequestRepository()) instanceof ExpenseRequestProcessor);
    }

    @Test
    void aFactoryRefusesAFormOfAnotherFamily() {
        TestSupport t = new TestSupport();
        assertThrows(IllegalArgumentException.class,
                () -> new LeaveRequestFactory().createRequest(t.anil, RequestForm.expense(100, "x", true)));
        assertThrows(IllegalArgumentException.class,
                () -> new ExpenseRequestFactory().createRequest(t.anil, null));
    }

    @Test
    void appContextPicksTheFactoryFromTheForm() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = t.ctx.createRequest(t.anil, RequestForm.expense(300, "travel", true));
        t.ctx.getService().submitRequest(r);       // processed by the processor of the same family
        assertEquals("SUBMITTED", r.getStateName());
        assertEquals("TRAVEL", ((ExpenseRequest) r).getCategory());
    }
}
