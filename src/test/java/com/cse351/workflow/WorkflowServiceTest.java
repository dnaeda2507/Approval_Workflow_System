package com.cse351.workflow;

import com.cse351.workflow.app.DemoScenario;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowServiceTest {

    @Test
    void pendingListShowsOnlyRequestsForThatRole() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        ApprovalRequest r = new ExpenseRequest(t.anil, 5_000, "EQUIPMENT", true);
        s.submitRequest(r);
        assertEquals(1, s.listPendingFor(t.baris).size());
        assertEquals(0, s.listPendingFor(t.alpBora).size());

        s.approve(r.getId(), t.baris);
        assertEquals(0, s.listPendingFor(t.baris).size());
        assertEquals(1, s.listPendingFor(t.alpBora).size());
    }

    @Test
    void myRequestsListsOnlyTheRequestersOwn() {
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        s.submitRequest(new ExpenseRequest(t.anil, 100, "TRAVEL", true));
        s.submitRequest(new ExpenseRequest(t.baris, 100, "TRAVEL", true));
        assertEquals(1, s.listRequestsOf(t.anil).size());
        assertEquals(1, s.listRequestsOf(t.baris).size());
    }

    @Test
    void unknownIdGivesAClearError() {
        TestSupport t = new TestSupport();
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().approve("EX-999", t.baris));
    }

    @Test
    void missingUserGivesAClearError() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getService().approve(r.getId(), null));
    }

    @Test
    void demoScenarioRunsEndToEnd() {
        TestSupport t = new TestSupport();
        List<String> log = new ArrayList<>();
        DemoScenario.run(t.ctx, log::add);

        long blocked = log.stream().filter(l -> l.startsWith("!Error")).count();
        assertEquals(11, blocked);                                  // every expected error happened
        assertTrue(log.stream().noneMatch(l -> l.contains("(no error)")));

        List<String> states = t.ctx.getService().listAll().stream().map(ApprovalRequest::getStateName).toList();
        assertEquals(List.of("APPROVED", "APPROVED", "SUBMITTED", "CANCELLED", "SUBMITTED", "APPROVED", "APPROVED",
                "APPROVED", "APPROVED"), states);
        assertEquals(13, t.anil.getRemainingLeaveDays());
    }

    @Test
    void demoGivesTheUsersChannelBackAndCanRunTwice() {
        // regression: the demo always switched Anil back to "In-app", whatever he had chosen
        TestSupport t = new TestSupport();
        t.ctx.getDispatcher().setChannel(t.anil, "SMS");
        List<String> log = new ArrayList<>();
        DemoScenario.run(t.ctx, log::add);
        DemoScenario.run(t.ctx, log::add);
        assertEquals("SMS", t.ctx.getDispatcher().channelOf(t.anil).getName());
        assertTrue(log.stream().noneMatch(l -> l.startsWith("!Skipped")));
        assertEquals(t.ctx.getService().today(), java.time.LocalDate.now());
    }

    @Test
    void demoDoesNotStopOrTouchTheUsersOwnDelegations() {
        // regression: a delegation planned by a user made the demo stop at step 14
        TestSupport t = new TestSupport();
        WorkflowService s = t.ctx.getService();
        java.time.LocalDate later = java.time.LocalDate.now().plusDays(20);
        s.startDelegation(t.baris, t.eda, later, null);
        s.startDelegation(t.alpBora, t.alper, later, later.plusDays(2));
        List<String> log = new ArrayList<>();
        DemoScenario.run(t.ctx, log::add);

        assertTrue(log.stream().anyMatch(l -> l.startsWith("!Skipped")));
        assertEquals(t.eda, s.delegationOf(t.baris).substitute());          // the users' delegations are untouched
        assertEquals(later, s.delegationOf(t.alpBora).from());
        assertEquals(null, s.delegationOf(t.eda));                          // the demo's own one is gone
        assertTrue(t.ctx.getService().listAll().stream()
                .filter(r -> r.getSummary().startsWith("20,000") || r.getSummary().startsWith("20.000"))
                .allMatch(r -> r.getStateName().equals("APPROVED")));
    }

    @Test
    void draftIsShownWithoutAnId() {
        TestSupport t = new TestSupport();
        ApprovalRequest draft = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        assertTrue(draft.toString().startsWith("(draft)"), draft.toString());
    }
}
