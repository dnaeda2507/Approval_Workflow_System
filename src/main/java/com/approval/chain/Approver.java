package com.approval.chain;

import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;
import com.approval.model.RequestType;
import com.approval.model.Role;

import java.util.EnumMap;
import java.util.Map;

/**
 * Chain of Responsibility pattern: Handler (abstract).
 *
 * Each approver level (DepartmentManager, FinanceManager, ...) is one link of the chain and
 * only knows the next link. A level has a limit for each request type:
 * if the request value is within the limit, this level is enough and the chain stops;
 * otherwise the request is passed on to the next level.
 */
public abstract class Approver {

    /** Highest value this level may approve, per request type. */
    protected final Map<RequestType, Double> limits = new EnumMap<>(RequestType.class);

    /** The next link of the chain (null at the end). */
    protected Approver next;

    /**
     * Sets the next link and returns it, so a chain can be built in one line:
     * teamLead.setNext(manager).setNext(director);
     */
    public Approver setNext(Approver next) {
        this.next = next;
        return next;
    }

    public Approver getNext() {
        return next;
    }

    /**
     * Called when a real user presses "approve".
     *
     * @return null if the chain ends here (this level is enough),
     *         otherwise the next approver who must approve.
     * @throws IllegalStateException if the user is not of this level's role
     */
    public Approver handle(ApprovalRequest r, Employee by) {
        if (!canHandle(by)) {
            throw new IllegalStateException("Only " + getRole() + " can approve at this level");
        }
        if (canFinalize(r)) {
            return null;                    // this level is enough
        }
        if (next == null) {
            throw new IllegalStateException("No higher approver for this request");
        }
        return next;                        // pass to the next level
    }

    /** Only a user whose role matches this level may approve here. */
    public boolean canHandle(Employee e) {
        return e.getRole() == getRole();
    }

    /** True if this level's limit covers the request (a missing limit means no). */
    protected boolean canFinalize(ApprovalRequest r) {
        Double limit = limits.get(r.getType());
        return limit != null && r.getApprovalValue() <= limit;
    }

    public abstract Role getRole();
}
