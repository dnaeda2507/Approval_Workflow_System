package com.cse351.workflow.factory;

import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.model.RequestType;

import java.time.LocalDate;

/**
 * What the user typed into a "new request" form (CLI or GUI). The user interfaces do not
 * create request objects themselves: they fill a form and let the matching factory create it.
 * Fields that a request type does not use stay empty.
 */
public record RequestForm(RequestType type,
                          LeaveType leaveType, LocalDate startDate, LocalDate endDate, String reason,
                          double amount, String category, boolean hasReceipt, String destination) {

    public static RequestForm leave(LeaveType leaveType, LocalDate startDate, LocalDate endDate, String reason) {
        return new RequestForm(RequestType.LEAVE, leaveType, startDate, endDate, reason, 0, null, false, null);
    }

    public static RequestForm expense(double amount, String category, boolean hasReceipt) {
        return new RequestForm(RequestType.EXPENSE, null, null, null, null, amount, category, hasReceipt, null);
    }

    /** reason = purpose of the trip, amount = estimated cost. */
    public static RequestForm travel(String destination, LocalDate startDate, LocalDate endDate,
                                     double estimatedCost, String purpose) {
        return new RequestForm(RequestType.TRAVEL, null, startDate, endDate, purpose, estimatedCost, null, false,
                destination);
    }
}
