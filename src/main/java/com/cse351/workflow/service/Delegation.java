package com.cse351.workflow.service;

import com.cse351.workflow.model.Employee;

import java.time.LocalDate;

/**
 * A delegation (vekalet): from 'from' (its first day) until 'until' (its last day),
 * 'absent' is away and 'substitute' approves for them.
 * A delegation whose first day is still ahead is "planned": nothing changes until that day.
 * 'until' == null: it lasts until it is ended by hand.
 */
public record Delegation(Employee absent, Employee substitute, LocalDate from, LocalDate until) {

    public Delegation {
        if (from == null) {
            throw new IllegalArgumentException("The first day of the delegation is required");
        }
    }

    /** True once the first day has come. */
    public boolean hasStartedOn(LocalDate day) {
        return !day.isBefore(from);
    }

    /** True if the delegation is over on the given day. */
    public boolean isExpiredOn(LocalDate day) {
        return until != null && day.isAfter(until);
    }

    /** True if the two periods share at least one day (an open end counts as "forever"). */
    public boolean overlaps(LocalDate otherFrom, LocalDate otherUntil) {
        boolean startsBeforeOtherEnds = otherUntil == null || !from.isAfter(otherUntil);
        boolean otherStartsBeforeThisEnds = until == null || !otherFrom.isAfter(until);
        return startsBeforeOtherEnds && otherStartsBeforeThisEnds;
    }

    /** e.g. "2026-12-10 - 2026-12-14" or "from 2026-12-10 (no end date)". */
    public String period() {
        return until == null ? "from " + from + " (no end date)" : from + " - " + until;
    }
}
