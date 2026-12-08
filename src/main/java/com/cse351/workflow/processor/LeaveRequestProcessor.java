package com.cse351.workflow.processor;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.chain.DepartmentManager;
import com.cse351.workflow.chain.GeneralManager;
import com.cse351.workflow.chain.HRManager;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.service.RequestRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Template Method: ConcreteClass for leave requests. */
public class LeaveRequestProcessor extends RequestProcessor {

    /** Used to find the requester's other leaves and trips (overlap check). */
    private final RequestRepository repository;

    public LeaveRequestProcessor(RequestRepository repository) {
        this.repository = repository;
    }

    /** Without a repository: no other requests are known (handy in unit tests). */
    public LeaveRequestProcessor() {
        this(new RequestRepository());
    }

    @Override
    protected void validate(ApprovalRequest r) {
        if (!(r instanceof LeaveRequest leave)) {
            throw new IllegalArgumentException("LeaveRequestProcessor can only process leave requests");
        }
        if (leave.getStartDate() == null || leave.getEndDate() == null) {
            throw new IllegalArgumentException("Start and end date are required");
        }
        LeaveType type = leave.getLeaveType();
        LocalDate earliest = LocalDate.now().minusDays(type.maxDaysInPast());
        if (leave.getStartDate().isBefore(earliest)) {
            throw new IllegalArgumentException(type.maxDaysInPast() == 0
                    ? "Leave cannot start in the past"
                    : type + " leave can start at most " + type.maxDaysInPast() + " days in the past");
        }
        if (leave.getEndDate().isBefore(leave.getStartDate())) {
            throw new IllegalArgumentException("End date must not be before start date");
        }
        // unpaid and sick leave use no balance, so their length needs its own upper bound
        if (ChronoUnit.DAYS.between(leave.getStartDate(), leave.getEndDate()) >= 365) {
            throw new IllegalArgumentException("A single leave cannot be longer than one year");
        }
        if (leave.getDays() == 0) {
            throw new IllegalArgumentException("The leave has no working days (weekends are not counted)");
        }
        if (leave.getReason() == null || leave.getReason().isBlank()) {
            throw new IllegalArgumentException("A reason is required for a leave request");
        }
        // remaining days already exclude other pending annual leaves (LeaveBalanceUpdater reserves them)
        int remaining = leave.getRequester().getRemainingLeaveDays();
        if (type.usesBalance() && leave.getDays() > remaining) {
            throw new IllegalArgumentException("Not enough leave days: requested "
                    + leave.getDays() + ", remaining " + remaining);
        }
        checkNoOverlap(leave);
    }

    /** The requester may not have another pending or approved leave or business trip on any of the same days. */
    private void checkNoOverlap(LeaveRequest leave) {
        DateConflicts.check(repository, leave.getRequester(), leave.getStartDate(), leave.getEndDate(), true);
    }

    /**
     * Annual and unpaid leave: DepartmentManager -> HRManager(7 days) -> GeneralManager.
     * Sick leave: DepartmentManager -> HRManager(no limit) -> GeneralManager, so it ends at HR;
     * the GeneralManager is only reached when the requester is the HR manager (own level removed).
     */
    @Override
    protected Approver buildChain(ApprovalRequest r) {
        boolean sick = ((LeaveRequest) r).getLeaveType() == LeaveType.SICK;
        Approver head = new DepartmentManager();
        head.setNext(sick ? new HRManager(Double.MAX_VALUE) : new HRManager())
            .setNext(new GeneralManager());
        return head;
    }
}
