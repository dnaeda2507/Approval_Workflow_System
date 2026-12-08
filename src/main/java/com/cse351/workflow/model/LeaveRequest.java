package com.cse351.workflow.model;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** A leave (izin) request. Approval value = number of working days (Monday to Friday). */
public class LeaveRequest extends ApprovalRequest {
    private final LeaveType leaveType;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String reason;

    public LeaveRequest(Employee requester, LeaveType leaveType, LocalDate startDate, LocalDate endDate, String reason) {
        super(requester);
        this.leaveType = leaveType == null ? LeaveType.ANNUAL : leaveType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.reason = reason;
    }

    /** Annual leave (the most common case). */
    public LeaveRequest(Employee requester, LocalDate startDate, LocalDate endDate, String reason) {
        this(requester, LeaveType.ANNUAL, startDate, endDate, reason);
    }

    /**
     * Working days between the two dates, both included. Saturdays and Sundays are not counted
     * (public holidays are not handled). 0 if a date is missing or the dates are reversed.
     */
    public int getDays() {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            return 0;
        }
        int days = 0;
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days++;
            }
        }
        return days;
    }

    /** True if the two leaves share at least one calendar day. */
    public boolean overlaps(LeaveRequest other) {
        return !endDate.isBefore(other.startDate) && !other.endDate.isBefore(startDate);
    }

    @Override
    public RequestType getType() { return RequestType.LEAVE; }

    @Override
    public double getApprovalValue() { return getDays(); }

    @Override
    public String getSummary() {
        return leaveType + ", " + getDays() + " working day(s), " + startDate + " -> " + endDate + " (" + reason + ")";
    }

    public LeaveType getLeaveType() { return leaveType; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getReason() { return reason; }
}
