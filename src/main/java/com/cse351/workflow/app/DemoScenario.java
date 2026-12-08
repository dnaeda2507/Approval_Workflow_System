package com.cse351.workflow.app;

import com.cse351.workflow.factory.RequestForm;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.notification.NotificationChannel;
import com.cse351.workflow.service.WorkflowService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * The demo scenario from CLAUDE.md, run step by step. Used by the CLI (--demo or menu 9)
 * and the GUI ("Run demo scenario"). Expected errors are caught and shown.
 * Dates are relative to next Monday, so the demo works on any day.
 *
 * The demo may be started after the users have already worked with the application (GUI button,
 * CLI menu 9). It therefore gives Anil's notification channel back at the end, skips the delegation
 * steps (with a message) if the people involved already have delegations of their own, and only
 * moves the clock when no other delegation could be started or ended by that.
 */
public final class DemoScenario {

    /** Every run uses later weeks, so running the demo again does not clash with the leaves of the last run. */
    private static final AtomicInteger RUNS = new AtomicInteger();

    private DemoScenario() { }

    /** @param log receives step titles (prefix "#") and results / errors (prefix "!") */
    public static void run(AppContext ctx, Consumer<String> log) {
        WorkflowService s = ctx.getService();
        Employee anil = ctx.user(Role.EMPLOYEE);
        Employee baris = ctx.user(Role.DEPARTMENT_MANAGER);
        Employee eda = ctx.user(Role.HR_MANAGER);
        Employee alpBora = ctx.user(Role.FINANCE_MANAGER);
        Employee alper = ctx.user(Role.GENERAL_MANAGER);
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .plusWeeks(5L * RUNS.getAndIncrement());

        log.accept("#1) " + anil.getName() + " submits a 5,000 TL expense -> waits for DEPARTMENT_MANAGER");
        ApprovalRequest expense = ctx.createRequest(anil, RequestForm.expense(5_000, "equipment", true));
        s.submitRequest(expense);

        log.accept("#2) " + baris.getName() + " approves -> over the 1,000 TL limit -> FINANCE_MANAGER");
        s.approve(expense.getId(), baris);

        log.accept("#3) " + alpBora.getName() + " approves -> within 10,000 TL -> APPROVED");
        s.approve(expense.getId(), alpBora);

        log.accept("#4) " + alpBora.getName() + " tries to reject the approved request -> State pattern blocks it");
        attempt(log, () -> s.reject(expense.getId(), alpBora, "changed my mind"));

        log.accept("#5) 1 day of annual leave -> " + baris.getName() + " alone can approve it (limit 2 days)");
        ApprovalRequest oneDay = ctx.createRequest(anil,
                RequestForm.leave(LeaveType.ANNUAL, monday, monday, "Doctor appointment"));
        s.submitRequest(oneDay);
        s.approve(oneDay.getId(), baris);
        log.accept("!" + anil.getName() + " now has " + anil.getRemainingLeaveDays() + " leave day(s) left");

        log.accept("#6) An 800 TL expense; " + alpBora.getName() + " tries to approve it -> wrong role");
        ApprovalRequest small = ctx.createRequest(anil, RequestForm.expense(800, "travel", true));
        s.submitRequest(small);
        attempt(log, () -> s.approve(small.getId(), alpBora));
        log.accept("!" + small.getId() + " is still waiting for " + baris.getName());

        log.accept("#7) 5 days of annual leave, then cancelled -> the reserved days are given back");
        ApprovalRequest fiveDays = ctx.createRequest(anil,
                RequestForm.leave(LeaveType.ANNUAL, monday.plusWeeks(1), monday.plusWeeks(1).plusDays(4), "Holiday"));
        s.submitRequest(fiveDays);
        log.accept("!After submitting: " + anil.getRemainingLeaveDays() + " day(s) left (5 reserved)");
        s.cancelRequest(fiveDays.getId(), anil);
        log.accept("!After cancelling: " + anil.getRemainingLeaveDays() + " day(s) left");

        log.accept("#8) Rejecting without a reason, and HR approving an expense -> both blocked");
        attempt(log, () -> s.reject(small.getId(), baris, ""));
        attempt(log, () -> s.approve(small.getId(), eda));

        log.accept("#9) An expense without a receipt -> Template Method's validate() step fails");
        attempt(log, () -> s.submitRequest(ctx.createRequest(anil, RequestForm.expense(200, "travel", false))));

        log.accept("#10) " + baris.getName() + " submits his own 900 TL expense -> his level is skipped");
        ApprovalRequest own = ctx.createRequest(baris, RequestForm.expense(900, "training", true));
        s.submitRequest(own);
        attempt(log, () -> s.approve(own.getId(), baris));
        log.accept("!" + own.getId() + " is waiting for " + own.getCurrentApprover().getRole());

        log.accept("#11) 4 days of SICK leave -> ends at HR, the annual balance is not used");
        ApprovalRequest sick = ctx.createRequest(anil,
                RequestForm.leave(LeaveType.SICK, monday.plusWeeks(2), monday.plusWeeks(2).plusDays(3), "Flu"));
        s.submitRequest(sick);
        s.approve(sick.getId(), baris);
        s.approve(sick.getId(), eda);
        log.accept("!" + sick.getId() + " is " + sick.getStateName() + "; "
                + anil.getName() + " still has " + anil.getRemainingLeaveDays() + " day(s)");

        log.accept("#12) Overlapping leave and weekend-only leave -> refused by validate()");
        attempt(log, () -> s.submitRequest(ctx.createRequest(anil,
                RequestForm.leave(LeaveType.ANNUAL, monday, monday.plusDays(1), "Trip"))));
        attempt(log, () -> s.submitRequest(ctx.createRequest(anil,
                RequestForm.leave(LeaveType.ANNUAL, monday.plusDays(5), monday.plusDays(6), "Weekend"))));

        log.accept("#13) " + anil.getName() + " switches his notifications to e-mail (Strategy)");
        NotificationChannel anilsChannel = ctx.getDispatcher().channelOf(anil);   // given back after step 15
        ctx.getDispatcher().setChannel(anil, "E-mail");
        log.accept("!From now on " + anil.getName() + "'s notifications are sent by "
                + ctx.getDispatcher().channelOf(anil).getName());

        log.accept("#14) " + baris.getName() + " is away and delegates to " + alper.getName()
                + "; a 600 TL expense is approved by the substitute");
        boolean delegated = startDemoDelegation(s, log, () ->
                s.startDelegation(baris, alper, s.today().plusDays(6)));
        if (delegated) {
            ApprovalRequest small600 = ctx.createRequest(anil, RequestForm.expense(600, "office", true));
            s.submitRequest(small600);
            attempt(log, () -> s.approve(small600.getId(), baris));
            s.approve(small600.getId(), alper);
            log.accept("!" + small600.getId() + " is " + small600.getStateName());
        }

        log.accept("#15) A 20,000 TL expense: " + alper.getName() + " may not approve it for "
                + baris.getName() + ", because it will reach him later as GENERAL_MANAGER");
        ApprovalRequest big = ctx.createRequest(anil, RequestForm.expense(20_000, "hardware", true));
        s.submitRequest(big);
        if (delegated) {
            attempt(log, () -> s.approve(big.getId(), alper));
            s.endDelegation(baris);   // only the delegation the demo started itself
            log.accept("!" + baris.getName() + " is back; three different people approve it");
        }
        s.approve(big.getId(), baris);
        s.approve(big.getId(), alpBora);
        s.approve(big.getId(), alper);
        log.accept("!" + big.getId() + " is " + big.getStateName());
        ctx.getDispatcher().setChannel(anil, anilsChannel);

        log.accept("#16) A 12,000 TL business trip (new request type, Abstract Factory) -> FINANCE_MANAGER;"
                + " no trip on a leave day");
        ApprovalRequest trip = ctx.createRequest(anil, RequestForm.travel("berlin",
                monday.plusWeeks(3), monday.plusWeeks(3).plusDays(2), 12_000, "Conference"));
        s.submitRequest(trip);
        s.approve(trip.getId(), baris);
        s.approve(trip.getId(), alpBora);
        log.accept("!" + trip.getId() + " is " + trip.getStateName() + " (" + trip.getSummary() + ")");
        // the same person cannot be on leave and on a business trip on the same day (leave of step 5)
        attempt(log, () -> s.submitRequest(ctx.createRequest(anil, RequestForm.travel("Ankara",
                monday, monday, 2_000, "Customer visit"))));

        log.accept("#17) " + eda.getName() + " plans her leave for tomorrow and the day after: the delegation"
                + " starts and ends by itself (the demo moves the clock on)");
        LocalDate now = s.today();
        if (!startDemoDelegation(s, log, () -> s.startDelegation(eda, alpBora, now.plusDays(1), now.plusDays(2)))) {
            return;
        }
        log.accept("!Today: planned " + s.delegationOf(eda).period() + "; " + eda.getName()
                + (eda.isAway() ? " is already away" : " still approves as usual"));
        if (s.listDelegations().size() > 1) {
            // moving the clock would also start / end the users' own delegations: cancel the demo's one instead
            s.endDelegation(eda);
            log.accept("!(the clock is not moved because other delegations exist; the planned delegation is cancelled)");
            return;
        }
        try {
            s.setToday(() -> now.plusDays(1));
            s.updateDelegations();
            log.accept("!Tomorrow: " + eda.getName() + (eda.isAway() ? " is away" : " is not away")
                    + ", " + alpBora.getName() + " acts for " + alpBora.getActingRoles());
            s.setToday(() -> now.plusDays(3));
            s.updateDelegations();
            log.accept("!Three days later: " + eda.getName()
                    + (eda.isAway() ? " is still away" : " is back automatically"));
        } finally {
            s.setToday(LocalDate::now);
        }
    }

    /**
     * Starts a delegation for the demo. If the users involved already have delegations of their own,
     * the demo does not touch them: it says so and returns false (the step is skipped).
     */
    private static boolean startDemoDelegation(WorkflowService s, Consumer<String> log, Runnable start) {
        try {
            start.run();
            return true;
        } catch (IllegalStateException | IllegalArgumentException e) {
            log.accept("!Skipped (existing delegation): " + e.getMessage());
            return false;
        }
    }

    private static void attempt(Consumer<String> log, Runnable action) {
        try {
            action.run();
            log.accept("!(no error)");
        } catch (IllegalStateException | IllegalArgumentException e) {
            log.accept("!Error: " + e.getMessage());
        }
    }
}
