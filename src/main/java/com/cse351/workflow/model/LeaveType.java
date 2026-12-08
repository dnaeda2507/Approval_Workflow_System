package com.cse351.workflow.model;

/**
 * Kinds of leave. They differ in their approval chain (see LeaveRequestProcessor)
 * and in these two rules.
 */
public enum LeaveType {
    /** Uses the yearly leave balance. Cannot start in the past. */
    ANNUAL(true, 0),
    /** Does not use the balance. Ends at HR. May be reported up to 3 days late. */
    SICK(false, 3),
    /** Does not use the balance. Same chain as annual leave. */
    UNPAID(false, 0);

    private final boolean usesBalance;
    private final int maxDaysInPast;

    LeaveType(boolean usesBalance, int maxDaysInPast) {
        this.usesBalance = usesBalance;
        this.maxDaysInPast = maxDaysInPast;
    }

    public boolean usesBalance() { return usesBalance; }

    /** How many days before today the leave may start (0 = today at the earliest). */
    public int maxDaysInPast() { return maxDaysInPast; }
}
