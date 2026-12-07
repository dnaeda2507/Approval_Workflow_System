package com.cse351.workflow.service;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.observer.RequestObserver;
import com.cse351.workflow.processor.RequestProcessor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The only class the user interfaces talk to. It contains no business rules itself:
 * it finds the request and lets the patterns do the work.
 */
public class WorkflowService {

    private final RequestRepository repository;
    private final Map<RequestType, RequestProcessor> processors;
    private final List<RequestObserver> defaultObservers;
    /** absent user's id -> their delegation */
    private final Map<String, Delegation> delegations = new LinkedHashMap<>();
    /** "Today" - replaceable so tests (and the demo) can move the clock forward. */
    private Supplier<LocalDate> today = LocalDate::now;

    public WorkflowService(RequestRepository repository,
                           Map<RequestType, RequestProcessor> processors,
                           List<RequestObserver> defaultObservers) {
        this.repository = repository;
        this.processors = processors;
        this.defaultObservers = defaultObservers;
    }

    /**
     * Attaches the observers (before processing, so they see SUBMITTED), runs the
     * Template Method and stores the request. Invalid requests are not stored.
     */
    public void submitRequest(ApprovalRequest r) {
        updateDelegations();
        if (r == null) {
            throw new IllegalArgumentException("A request is required");
        }
        RequestProcessor processor = processors.get(r.getType());
        if (processor == null) {
            throw new IllegalArgumentException("No processor registered for " + r.getType());
        }
        defaultObservers.forEach(r::attach);
        processor.process(r);
        repository.save(r);
    }

    public void approve(String id, Employee by) {
        updateDelegations();
        findRequest(id).approve(requireUser(by));
    }

    public void reject(String id, Employee by, String reason) {
        updateDelegations();
        findRequest(id).reject(requireUser(by), reason);
    }

    public void cancelRequest(String id, Employee by) {
        updateDelegations();
        findRequest(id).cancel(requireUser(by));
    }

    /** Requests this user can approve right now (same rules as approving, see Approver.reasonCannotApprove). */
    public List<ApprovalRequest> listPendingFor(Employee e) {
        requireUser(e);
        updateDelegations();
        return repository.findAll().stream()
                .filter(r -> !r.isFinished())
                .filter(r -> r.getCurrentApprover() != null && r.getCurrentApprover().reasonCannotApprove(r, e) == null)
                .toList();
    }

    /** Requests created by this user. */
    public List<ApprovalRequest> listRequestsOf(Employee e) {
        requireUser(e);
        return repository.findAll().stream()
                .filter(r -> r.getRequester().getId().equals(e.getId()))
                .toList();
    }

    public List<ApprovalRequest> listAll() {
        return repository.findAll();
    }

    // ---------- delegation (vekalet) ----------

    /** Delegation from today until it is ended by hand. */
    public void startDelegation(Employee absent, Employee substitute) {
        startDelegation(absent, substitute, null, null);
    }

    /** Delegation from today until 'until' (null = no end date). */
    public void startDelegation(Employee absent, Employee substitute, LocalDate until) {
        startDelegation(absent, substitute, null, until);
    }

    /**
     * While 'absent' is away, 'substitute' approves for the absent user's role.
     * The absent user cannot approve while the delegation is running.
     * @param from  first day of the delegation; null = today. A later day plans the delegation:
     *              it starts by itself on that day (see updateDelegations)
     * @param until last day of the delegation (it ends by itself the day after); null = no end date
     */
    public void startDelegation(Employee absent, Employee substitute, LocalDate from, LocalDate until) {
        requireUser(absent);
        requireUser(substitute);
        updateDelegations();
        LocalDate day = today.get();
        LocalDate first = from == null ? day : from;
        if (absent.getRole() == Role.EMPLOYEE) {
            throw new IllegalArgumentException("Only managers can delegate their approvals");
        }
        if (substitute.getRole() == Role.EMPLOYEE) {
            throw new IllegalArgumentException("The substitute must be a manager");
        }
        if (absent.getId().equals(substitute.getId())) {
            throw new IllegalArgumentException("A user cannot be their own substitute");
        }
        if (first.isBefore(day)) {
            throw new IllegalArgumentException("The first day of the delegation must not be in the past");
        }
        if (until != null && until.isBefore(day)) {
            throw new IllegalArgumentException("The end date of the delegation must not be in the past");
        }
        if (until != null && until.isBefore(first)) {
            throw new IllegalArgumentException("The end date of the delegation must not be before its first day");
        }
        Delegation existing = delegations.get(absent.getId());
        if (existing != null) {
            throw new IllegalStateException(absent.isAway()
                    ? absent.getName() + " is already away"
                    : absent.getName() + " already has a planned delegation (" + existing.period()
                      + "); cancel it first");
        }
        Delegation substitutesOwn = delegations.get(substitute.getId());
        if (substitutesOwn != null && substitutesOwn.overlaps(first, until)) {
            throw new IllegalStateException(substitute.getName() + " is away during that time ("
                    + substitutesOwn.period() + ") and cannot be a substitute");
        }
        if (delegations.values().stream().anyMatch(d -> d.substitute().getId().equals(absent.getId())
                && d.overlaps(first, until))) {
            throw new IllegalStateException(absent.getName()
                    + " is a substitute for someone else during that time; end that delegation first");
        }
        Delegation d = new Delegation(absent, substitute, first, until);
        delegations.put(absent.getId(), d);
        if (d.hasStartedOn(day)) {
            activate(d);
        }
    }

    /**
     * The absent user is back (or cancels a planned delegation):
     * they approve again, the substitute stops acting for them.
     */
    public void endDelegation(Employee absent) {
        requireUser(absent);
        Delegation d = delegations.remove(absent.getId());
        if (d == null) {
            throw new IllegalStateException(absent.getName() + " is not away and has no planned delegation");
        }
        if (absent.isAway()) {
            absent.setAway(false);
            d.substitute().stopActingFor(absent.getRole());
        }
    }

    /**
     * Brings the delegations up to date with "today": ends every delegation whose last day
     * has passed and starts every planned delegation whose first day has come.
     * Called at the start of the service operations, so an expired delegation never lets a
     * substitute approve and a started one never lets the absent manager approve.
     */
    public void updateDelegations() {
        LocalDate day = today.get();
        for (Delegation d : new ArrayList<>(delegations.values())) {
            if (d.isExpiredOn(day)) {
                endDelegation(d.absent());
            }
        }
        for (Delegation d : delegations.values()) {
            if (d.hasStartedOn(day) && !d.absent().isAway()) {
                activate(d);
            }
        }
    }

    private static void activate(Delegation d) {
        d.absent().setAway(true);
        d.substitute().actFor(d.absent().getRole());
    }

    /** The substitute of a delegation that is running now; null if the user is not away. */
    public Employee substituteOf(Employee absent) {
        Delegation d = delegationOf(absent);
        return d == null || !absent.isAway() ? null : d.substitute();
    }

    /** The user's delegation - running (user is away) or planned - or null. */
    public Delegation delegationOf(Employee absent) {
        requireUser(absent);
        updateDelegations();
        return delegations.get(absent.getId());
    }

    /** Planned (not yet started) delegations in which this user will be the substitute. */
    public List<Delegation> plannedSubstitutionsOf(Employee substitute) {
        requireUser(substitute);
        return listDelegations().stream()
                .filter(d -> d.substitute().getId().equals(substitute.getId()) && !d.absent().isAway())
                .toList();
    }

    /** All delegations, running and planned. */
    public List<Delegation> listDelegations() {
        updateDelegations();
        return List.copyOf(delegations.values());
    }

    /** The day the service works with (normally the real date). */
    public LocalDate today() {
        return today.get();
    }

    /** Replaces "today" (tests and the demo move the clock forward with it). */
    public void setToday(Supplier<LocalDate> today) {
        this.today = today;
    }

    private static Employee requireUser(Employee e) {
        if (e == null) {
            throw new IllegalArgumentException("A user is required");
        }
        return e;
    }

    /** Throws IllegalArgumentException if the id is unknown. */
    public ApprovalRequest findRequest(String id) {
        ApprovalRequest r = repository.findById(id == null ? "" : id.trim().toUpperCase(Locale.ROOT));
        if (r == null) {
            throw new IllegalArgumentException("No request with id " + id);
        }
        return r;
    }
}
