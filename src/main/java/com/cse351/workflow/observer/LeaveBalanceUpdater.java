package com.cse351.workflow.observer;

import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.RequestEvent;

/**
 * Observer pattern: ConcreteObserver. Keeps the requester's remaining leave days correct.
 * Only ANNUAL leave uses the balance; SICK and UNPAID leave are ignored.
 *
 *   SUBMITTED            -> the days are reserved (deducted), so two pending requests
 *                           cannot together use more days than the employee has
 *   REJECTED / CANCELLED -> the reserved days are given back
 *   APPROVED             -> nothing to do, the days were already reserved
 */
public class LeaveBalanceUpdater implements RequestObserver {

    @Override
    public void update(RequestEvent e) {
        if (!(e.getRequest() instanceof LeaveRequest leave) || !leave.getLeaveType().usesBalance()) {
            return;
        }
        switch (e.getType()) {
            case SUBMITTED -> leave.getRequester().deductLeaveDays(leave.getDays());
            case REJECTED, CANCELLED -> {
                if (wasSubmitted(leave)) {   // a cancelled draft never reserved any days
                    leave.getRequester().restoreLeaveDays(leave.getDays());
                }
            }
            default -> { }
        }
    }

    private boolean wasSubmitted(LeaveRequest leave) {
        return leave.getHistory().stream().anyMatch(rec -> rec.getDecision().equals("SUBMITTED"));
    }
}
