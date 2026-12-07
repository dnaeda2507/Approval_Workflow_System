package com.cse351.workflow.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A user of the system. Approvers are employees too: their role decides which level they approve.
 * While a manager is away, another manager can act for their role (delegation, see WorkflowService).
 */
public class Employee {
    private final String id;
    private final String name;
    private final Role role;
    private int remainingLeaveDays;
    private boolean away;
    private final Set<Role> actingRoles = EnumSet.noneOf(Role.class);

    public Employee(String id, String name, Role role, int remainingLeaveDays) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.remainingLeaveDays = remainingLeaveDays;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Role getRole() { return role; }
    public int getRemainingLeaveDays() { return remainingLeaveDays; }

    /** Called by LeaveBalanceUpdater when a leave request is submitted (days are reserved). */
    public void deductLeaveDays(int days) {
        if (days < 0 || days > remainingLeaveDays) {
            throw new IllegalStateException(name + " does not have " + days + " leave day(s) left");
        }
        remainingLeaveDays -= days;
    }

    /** Called by LeaveBalanceUpdater when a submitted leave request is rejected or cancelled. */
    public void restoreLeaveDays(int days) {
        if (days < 0) {
            throw new IllegalArgumentException("days must not be negative");
        }
        remainingLeaveDays += days;
    }

    // ---------- delegation (vekalet) ----------

    /** An away user cannot approve; their role is handled by a substitute. */
    public boolean isAway() { return away; }

    public void setAway(boolean away) { this.away = away; }

    /** This user temporarily approves for another role as well (as a substitute). */
    public void actFor(Role otherRole) { actingRoles.add(otherRole); }

    public void stopActingFor(Role otherRole) { actingRoles.remove(otherRole); }

    public Set<Role> getActingRoles() { return Collections.unmodifiableSet(actingRoles); }

    /** True if this user may approve at a level of the given role right now. */
    public boolean canActAs(Role r) {
        return !away && (role == r || actingRoles.contains(r));
    }

    @Override
    public String toString() {
        return name + " (" + role + ")";
    }
}
