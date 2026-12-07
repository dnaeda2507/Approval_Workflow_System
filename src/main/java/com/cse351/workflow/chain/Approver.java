package com.cse351.workflow.chain;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.Role;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Chain of Responsibility: Handler.
 *
 * Approval is given by real users, so the chain does not run all at once:
 * handle() is called each time the user of the current level presses "approve".
 *   - wrong user for this level           -> IllegalStateException
 *   - value within this level's limit     -> returns null (chain ends, request approved)
 *   - otherwise                           -> returns the next handler (request waits for it)
 */
public abstract class Approver {

    protected final Map<RequestType, Double> limits;
    protected Approver next;

    protected Approver(Map<RequestType, Double> limits) {
        this.limits = limits;
    }

    /** Returns the given approver so a chain can be built in one line: a.setNext(b).setNext(c). */
    public Approver setNext(Approver next) {
        this.next = next;
        return next;
    }

    public Approver getNext() { return next; }

    public Approver handle(ApprovalRequest r, Employee by) {
        checkCanHandle(r, by);
        if (canFinalize(r)) {
            return null;
        }
        if (next == null) {
            // would only happen with a wrongly configured chain (last level must be unlimited)
            throw new IllegalStateException(r.getId() + " exceeds the limit of every approver");
        }
        return next;
    }

    /**
     * Returns this chain without the levels of the given role. Used so nobody approves their
     * own request: a department manager's expense skips the department manager level.
     * Returns null if no level is left.
     */
    public Approver withoutRole(Role role) {
        Approver rest = next == null ? null : next.withoutRole(role);
        if (getRole() == role) {
            return rest;
        }
        this.next = rest;
        return this;
    }

    /** True if some level from here to the end of the chain is allowed to give the final approval. */
    public boolean canReachApproval(ApprovalRequest r) {
        return canFinalize(r) || (next != null && next.canReachApproval(r));
    }

    /**
     * Only a user who can act as this level's role may approve or reject here:
     * the role's owner (if not away) or their substitute.
     */
    public boolean canHandle(Employee e) {
        return e.canActAs(getRole());
    }

    /** Throws IllegalStateException with a clear message if 'by' may not decide at this level. */
    public void checkCanHandle(ApprovalRequest r, Employee by) {
        if (!canHandle(by)) {
            throw new IllegalStateException(cannotHandleMessage(r, by));
        }
    }

    private String cannotHandleMessage(ApprovalRequest r, Employee by) {
        if (by.isAway() && by.getRole() == getRole()) {
            return by.getName() + " is away; approvals for " + getRole() + " are done by the substitute";
        }
        return "Only " + getRole() + " can decide on " + r.getId()
                + " at this level (" + by.getName() + " is " + by.getRole() + ")";
    }

    /**
     * Why 'e' may not APPROVE 'r' at this level, or null if they may. One person approves a request
     * only once:
     *   1. nobody approves their own request;
     *   2. only the role's owner (not away) or their substitute;
     *   3. nobody approves the same request twice;
     *   4. a substitute may not approve at the level they stand in for if the request will need
     *      them again later in their own role (e.g. the general manager standing in for the
     *      department manager on a request that will reach the general manager).
     * Rule 4 is checked before approving, so the request never gets stuck at the later level:
     * it waits at this level for the absent manager (or another substitute) instead.
     */
    public String reasonCannotApprove(ApprovalRequest r, Employee e) {
        if (e.getId().equals(r.getRequester().getId())) {
            return "You cannot approve your own request " + r.getId();
        }
        if (!canHandle(e)) {
            return cannotHandleMessage(r, e);
        }
        if (hasApproved(r, e)) {
            return e.getName() + " has already approved " + r.getId() + " at another level";
        }
        boolean actingAsSubstitute = e.getRole() != getRole();
        if (actingAsSubstitute) {
            for (Approver later : levelsNeededAfter(r)) {
                if (later.canHandle(e)) {
                    return e.getName() + " will approve " + r.getId() + " later as " + later.getRole()
                            + "; as a substitute for " + getRole() + " someone else has to approve this level";
                }
            }
        }
        return null;
    }

    /** Throws IllegalStateException with the reason if 'by' may not approve 'r' here. */
    public void checkMayApprove(ApprovalRequest r, Employee by) {
        String reason = reasonCannotApprove(r, by);
        if (reason != null) {
            throw new IllegalStateException(reason);
        }
    }

    /** The levels after this one that the request will still need (up to the one that can finalize it). */
    private List<Approver> levelsNeededAfter(ApprovalRequest r) {
        List<Approver> needed = new ArrayList<>();
        Approver level = this;
        while (level != null && !level.canFinalize(r)) {
            level = level.next;
            if (level != null) {
                needed.add(level);
            }
        }
        return needed;
    }

    private static boolean hasApproved(ApprovalRequest r, Employee e) {
        return r.getHistory().stream().anyMatch(rec -> rec.getApprover().getId().equals(e.getId())
                && (rec.getDecision().equals("FORWARDED") || rec.getDecision().equals("APPROVED")));
    }

    /** True if the request's value is within this level's limit. No limit for a type = cannot finalize. */
    protected boolean canFinalize(ApprovalRequest r) {
        return r.getApprovalValue() <= limits.getOrDefault(r.getType(), 0.0);
    }

    public abstract Role getRole();

    @Override
    public String toString() {
        return getClass().getSimpleName();
    }
}
