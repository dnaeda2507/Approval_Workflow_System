package com.cse351.workflow.processor;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.TravelRequest;
import com.cse351.workflow.service.RequestRepository;

import java.time.LocalDate;

/**
 * Helper for the validate() step of the Template Method: a person cannot be on two leaves, or on a leave and
 * a business trip, on the same day. Only pending or approved requests count (rejected and cancelled do not).
 */
final class DateConflicts {

    private DateConflicts() { }

    /**
     * Throws IllegalArgumentException if the requester has another pending or approved leave that shares a day
     * with start..end, or (when checkTrips is true) such a business trip.
     */
    static void check(RequestRepository repository, Employee requester, LocalDate start, LocalDate end,
                      boolean checkTrips) {
        for (ApprovalRequest other : repository.findAll()) {
            if (!other.getRequester().getId().equals(requester.getId()) || !isActiveOrApproved(other)) {
                continue;
            }
            if (other instanceof LeaveRequest o && overlaps(o.getStartDate(), o.getEndDate(), start, end)) {
                throw new IllegalArgumentException("Overlaps with " + o.getId() + " ("
                        + o.getStartDate() + " -> " + o.getEndDate() + ")");
            }
            if (checkTrips && other instanceof TravelRequest o && overlaps(o.getStartDate(), o.getEndDate(), start, end)) {
                throw new IllegalArgumentException("Overlaps with business trip " + o.getId() + " ("
                        + o.getStartDate() + " -> " + o.getEndDate() + ")");
            }
        }
    }

    /** Both periods include their first and last day. */
    private static boolean overlaps(LocalDate aStart, LocalDate aEnd, LocalDate bStart, LocalDate bEnd) {
        return !aEnd.isBefore(bStart) && !bEnd.isBefore(aStart);
    }

    private static boolean isActiveOrApproved(ApprovalRequest r) {
        String state = r.getStateName();
        return !state.equals("REJECTED") && !state.equals("CANCELLED");
    }
}
