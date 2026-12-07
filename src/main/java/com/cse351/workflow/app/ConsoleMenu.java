package com.cse351.workflow.app;

import com.cse351.workflow.factory.RequestForm;
import com.cse351.workflow.model.ApprovalRecord;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.notification.Delivery;
import com.cse351.workflow.notification.NotificationChannel;
import com.cse351.workflow.observer.Notification;
import com.cse351.workflow.service.Delegation;
import com.cse351.workflow.service.WorkflowService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Command-line interface. It knows no business rules: it reads input, calls the services
 * and prints the result. Errors from the patterns are shown, not thrown.
 *
 * Privacy: only the notifications of the logged-in user are printed. Everybody else's
 * notifications wait in their own inbox and are shown when they log in.
 */
public final class ConsoleMenu {

    private final AppContext ctx;
    private final WorkflowService service;
    private final Scanner in = new Scanner(System.in);
    private Employee currentUser;

    public ConsoleMenu() {
        // deliveries for the logged-in user are printed; the rest stay in the users' inboxes
        this.ctx = AppContext.create(this::onDelivery);
        this.service = ctx.getService();
        this.currentUser = ctx.user(Role.EMPLOYEE);
    }

    public void run() {
        System.out.println(Ansi.bold("=== Approval Workflow System (CLI) ==="));
        while (true) {
            System.out.println();
            System.out.println(Ansi.bold("Logged in as: " + currentUser) + statusLine());
            System.out.println("1) Switch user");
            System.out.println("2) New request");
            System.out.println("3) My requests (cancel)");
            System.out.println("4) Waiting for my approval (approve / reject)");
            System.out.println("5) Request history and audit log");
            System.out.println("6) My notifications");
            System.out.println("7) Notification channel (now: " + ctx.getDispatcher().channelOf(currentUser).getName() + ")");
            System.out.println("8) " + delegationOption());
            System.out.println("9) Run demo scenario");
            System.out.println("0) Exit");
            String choice = ask("Choice");
            try {
                switch (choice) {
                    case "1" -> switchUser();
                    case "2" -> createRequest();
                    case "3" -> showMyRequests();
                    case "4" -> showPendingApprovals();
                    case "5" -> showHistory();
                    case "6" -> showNotifications();
                    case "7" -> chooseChannel();
                    case "8" -> toggleDelegation();
                    case "9" -> runDemo();
                    case "0" -> { System.out.println("Bye!"); return; }
                    default -> System.out.println("Unknown option");
                }
            } catch (IllegalStateException | IllegalArgumentException e) {
                System.out.println("  " + Ansi.red("! " + e.getMessage()));
            }
        }
    }

    private String statusLine() {
        StringBuilder sb = new StringBuilder();
        sb.append("   leave days left: ").append(currentUser.getRemainingLeaveDays());
        sb.append("   waiting for you: ").append(service.listPendingFor(currentUser).size());
        Delegation d = service.delegationOf(currentUser);   // also starts / ends delegations by date
        if (d != null && currentUser.isAway()) {
            sb.append("   ").append(Ansi.yellow("[away" + (d.until() == null ? "" : " until " + d.until())
                    + ", substitute: " + d.substitute().getName() + "]"));
        } else if (d != null) {
            sb.append("   ").append(Ansi.yellow("[leave planned " + d.period()
                    + ", substitute: " + d.substitute().getName() + "]"));
        }
        if (!currentUser.getActingRoles().isEmpty()) {
            sb.append("   ").append(Ansi.yellow("[acting for " + currentUser.getActingRoles() + "]"));
        }
        for (Delegation planned : service.plannedSubstitutionsOf(currentUser)) {
            sb.append("   ").append(Ansi.yellow("[will act for " + planned.absent().getRole() + " "
                    + planned.period() + "]"));
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------

    private void switchUser() {
        currentUser = choose("User", ctx.getEmployees());
        showNewNotifications();
    }

    /** Right after logging in: the notifications that arrived while the user was not logged in. */
    private void showNewNotifications() {
        List<Notification> unread = ctx.getInbox().unreadOf(currentUser);
        if (unread.isEmpty()) {
            return;
        }
        System.out.println("  " + Ansi.bold("You have " + unread.size() + " new notification(s):"));
        for (Notification n : unread) {
            System.out.println("    " + n.event().getTimestamp().toLocalTime().withNano(0) + "  " + n.text());
        }
        ctx.getInbox().markAllRead(currentUser);
    }

    private void createRequest() {
        String type = ask("Type: 1) Leave  2) Expense  3) Travel");
        RequestForm form;
        if (type.equals("1")) {
            LeaveType leaveType = choose("Leave type", List.of(LeaveType.values()));
            LocalDate start = readDate("Start date (yyyy-mm-dd)");
            LocalDate end = readDate("End date (yyyy-mm-dd)");
            form = RequestForm.leave(leaveType, start, end, ask("Reason"));
        } else if (type.equals("2")) {
            double amount = readDouble("Amount (TL)");
            String category = ask("Category (e.g. TRAVEL, EQUIPMENT, TRAINING)");
            boolean receipt = ask("Receipt attached? (y/n)").equalsIgnoreCase("y");
            form = RequestForm.expense(amount, category, receipt);
        } else if (type.equals("3")) {
            String destination = ask("Destination");
            LocalDate start = readDate("Start date (yyyy-mm-dd)");
            LocalDate end = readDate("End date (yyyy-mm-dd)");
            double cost = readDouble("Estimated cost (TL)");
            form = RequestForm.travel(destination, start, end, cost, ask("Purpose"));
        } else {
            throw new IllegalArgumentException("Invalid type");
        }
        ApprovalRequest r = ctx.createRequest(currentUser, form);   // Abstract Factory
        service.submitRequest(r);
        System.out.println("  " + Ansi.green("Request " + r.getId() + " submitted, waiting for "
                + r.getCurrentApprover().getRole()));
    }

    private void showMyRequests() {
        List<ApprovalRequest> mine = service.listRequestsOf(currentUser);
        if (mine.isEmpty()) {
            System.out.println("  (you have no requests)");
            return;
        }
        mine.forEach(r -> System.out.println("  " + r));
        String id = ask("Id to cancel (Enter = back)");
        if (!id.isEmpty()) {
            service.cancelRequest(id, currentUser);
            System.out.println("  " + Ansi.green(id.toUpperCase(Locale.ROOT) + " cancelled."));
        }
    }

    private void showPendingApprovals() {
        List<ApprovalRequest> pending = service.listPendingFor(currentUser);
        if (pending.isEmpty()) {
            System.out.println("  (nothing is waiting for you)");
            return;
        }
        pending.forEach(r -> System.out.println("  " + r));
        String id = ask("Id (Enter = back)");
        if (id.isEmpty()) {
            return;
        }
        service.findRequest(id);   // unknown id -> error before asking anything else
        String action = ask("a) approve  r) reject");
        if (action.equalsIgnoreCase("a")) {
            service.approve(id, currentUser);
            ApprovalRequest r = service.findRequest(id);
            System.out.println("  " + Ansi.green(r.getId() + " is now " + r.getStateName()
                    + (r.getCurrentApprover() == null ? "" : ", waiting for " + r.getCurrentApprover().getRole())));
        } else if (action.equalsIgnoreCase("r")) {
            service.reject(id, currentUser, ask("Reason"));
            System.out.println("  " + Ansi.green(id.toUpperCase(Locale.ROOT) + " rejected."));
        } else {
            System.out.println("  Unknown action");
        }
    }

    private void showHistory() {
        service.listAll().forEach(r -> System.out.println("  " + r));
        String id = ask("Id for history (Enter = full audit log)");
        if (id.isEmpty()) {
            ctx.getAuditLogger().getEntries().forEach(e -> System.out.println("  " + e));
            return;
        }
        ApprovalRequest r = service.findRequest(id);
        System.out.println("  " + r);
        for (ApprovalRecord rec : r.getHistory()) {
            System.out.println("    - " + rec);
        }
    }

    /** The user's own notification history (new ones are marked, then everything counts as read). */
    private void showNotifications() {
        List<Notification> all = ctx.getInbox().inboxOf(currentUser);
        int unread = ctx.getInbox().unreadCount(currentUser);
        if (all.isEmpty()) {
            System.out.println("  (no notifications)");
            return;
        }
        for (int i = 0; i < all.size(); i++) {
            boolean isNew = i >= all.size() - unread;
            String line = (isNew ? "NEW " : "    ") + all.get(i).event().getTimestamp().toLocalTime().withNano(0)
                    + "  " + all.get(i).text();
            System.out.println("  " + (isNew ? Ansi.bold(line) : Ansi.gray(line)));
        }
        ctx.getInbox().markAllRead(currentUser);
    }

    /** Strategy: the user picks how they want to be notified. */
    private void chooseChannel() {
        NotificationChannel channel = choose("Channel", ctx.getDispatcher().getChannels());
        ctx.getDispatcher().setChannel(currentUser, channel);
        System.out.println("  " + Ansi.green("Notifications for " + currentUser.getName() + " now go by " + channel.getName()));
    }

    private String delegationOption() {
        Delegation d = service.delegationOf(currentUser);
        if (d == null) {
            return "I am away (delegate my approvals, from today or a later day)";
        }
        return currentUser.isAway() ? "I am back (end delegation)" : "Cancel my planned delegation (" + d.period() + ")";
    }

    private void toggleDelegation() {
        Delegation current = service.delegationOf(currentUser);   // also starts / ends delegations by date
        if (current != null) {
            boolean wasAway = currentUser.isAway();
            service.endDelegation(currentUser);
            System.out.println("  " + Ansi.green(wasAway ? "Welcome back, " + currentUser.getName()
                    : "Planned delegation (" + current.period() + ") cancelled"));
            return;
        }
        List<Employee> candidates = ctx.getEmployees().stream()
                .filter(e -> e != currentUser && e.getRole() != Role.EMPLOYEE)
                .toList();
        if (currentUser.getRole() == Role.EMPLOYEE || candidates.isEmpty()) {
            throw new IllegalArgumentException("Only managers can delegate their approvals");
        }
        Employee substitute = choose("Substitute", candidates);
        LocalDate from = parseOptionalDate(ask("First day of the delegation (yyyy-mm-dd, Enter = today)"));
        LocalDate until = parseOptionalDate(ask("Last day of the delegation (yyyy-mm-dd, Enter = until I come back)"));
        service.startDelegation(currentUser, substitute, from, until);
        Delegation d = service.delegationOf(currentUser);
        if (currentUser.isAway()) {
            System.out.println("  " + Ansi.green(substitute.getName() + " approves for " + currentUser.getRole()
                    + " while " + currentUser.getName() + " is away"
                    + (until == null ? "" : " (ends automatically after " + until + ")")));
        } else {
            System.out.println("  " + Ansi.green("Planned: " + substitute.getName() + " approves for "
                    + currentUser.getRole() + " " + d.period() + "; until then " + currentUser.getName()
                    + " approves as usual"));
        }
    }

    /** Empty input = null; otherwise a yyyy-mm-dd date. */
    private static LocalDate parseOptionalDate(String text) {
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Please use the format yyyy-mm-dd");
        }
    }

    /** Runs the scripted demo (also available with the --demo argument). */
    public void runDemo() {
        System.out.println(Ansi.gray("(Logged in as " + currentUser.getName()
                + ": only " + currentUser.getName() + "'s notifications are shown)"));
        try {
            runDemoSteps();
        } catch (IllegalStateException | IllegalArgumentException e) {
            System.out.println("  " + Ansi.red("! Demo stopped: " + e.getMessage()));
        }
    }

    private void runDemoSteps() {
        DemoScenario.run(ctx, line -> {
            if (line.startsWith("#")) {
                System.out.println();
                System.out.println(Ansi.bold("---- " + line.substring(1) + " ----"));
            } else if (line.startsWith("!Error")) {
                System.out.println("  " + Ansi.red(line.substring(1)));
            } else {
                System.out.println("  " + line.substring(1));
            }
        });
        System.out.println();
        System.out.println(Ansi.bold("---- All requests ----"));
        service.listAll().forEach(r -> System.out.println("  " + r));

        // other users' notifications are private: only how many are waiting for them
        System.out.println();
        System.out.println(Ansi.bold("---- Notifications waiting in the other users' inboxes ----"));
        for (Employee e : ctx.getEmployees()) {
            if (e != currentUser) {
                System.out.println("  " + e.getName() + ": " + ctx.getInbox().unreadCount(e) + " new");
            }
        }
        System.out.println("  (log in as them with menu 1 to read them)");
    }

    // ---------------------------------------------------------------

    /** Prints a delivery only if it is for the logged-in user; it then counts as read. */
    private void onDelivery(Delivery d) {
        if (currentUser == null || !d.notification().to().getId().equals(currentUser.getId())) {
            return;   // not this user's business: it waits in the recipient's inbox
        }
        ctx.getInbox().markAllRead(currentUser);
        String text = "  " + d.text();
        switch (d.notification().event().getType()) {
            case APPROVED -> System.out.println(Ansi.green(text));
            case REJECTED -> System.out.println(Ansi.red(text));
            case FORWARDED -> System.out.println(Ansi.yellow(text));
            case SUBMITTED -> System.out.println(Ansi.blue(text));
            default -> System.out.println(Ansi.gray(text));
        }
    }

    private <T> T choose(String label, List<T> options) {
        for (int i = 0; i < options.size(); i++) {
            System.out.println("  " + (i + 1) + ") " + options.get(i));
        }
        int index = readInt(label) - 1;
        if (index < 0 || index >= options.size()) {
            throw new IllegalArgumentException("Invalid choice");
        }
        return options.get(index);
    }

    private String ask(String label) {
        System.out.print(label + ": ");
        return in.hasNextLine() ? in.nextLine().trim() : "0";
    }

    private int readInt(String label) {
        try {
            return Integer.parseInt(ask(label));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a number");
        }
    }

    private double readDouble(String label) {
        try {
            return Double.parseDouble(ask(label));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a number");
        }
    }

    private LocalDate readDate(String label) {
        try {
            return LocalDate.parse(ask(label));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Please use the format yyyy-mm-dd");
        }
    }
}
