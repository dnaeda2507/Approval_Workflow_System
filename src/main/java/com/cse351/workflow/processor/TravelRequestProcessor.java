package com.cse351.workflow.processor;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.chain.DepartmentManager;
import com.cse351.workflow.chain.FinanceManager;
import com.cse351.workflow.chain.GeneralManager;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.TravelRequest;
import com.cse351.workflow.service.RequestRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Template Method: ConcreteClass for business trips. */
public class TravelRequestProcessor extends RequestProcessor {

    static final int MAX_TRIP_DAYS = 60;

    /** Used to find the requester's leaves (a trip may not fall on a day of leave). */
    private final RequestRepository repository;

    public TravelRequestProcessor(RequestRepository repository) {
        this.repository = repository;
    }

    /** Without a repository: no leaves are known (handy in unit tests). */
    public TravelRequestProcessor() {
        this(new RequestRepository());
    }

    @Override
    protected void validate(ApprovalRequest r) {
        if (!(r instanceof TravelRequest trip)) {
            throw new IllegalArgumentException("TravelRequestProcessor can only process travel requests");
        }
        if (trip.getDestination() == null || trip.getDestination().isBlank()) {
            throw new IllegalArgumentException("A destination is required");
        }
        if (trip.getStartDate() == null || trip.getEndDate() == null) {
            throw new IllegalArgumentException("Start and end date are required");
        }
        if (trip.getStartDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("A trip cannot start in the past");
        }
        if (trip.getEndDate().isBefore(trip.getStartDate())) {
            throw new IllegalArgumentException("End date must not be before start date");
        }
        if (ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()) >= MAX_TRIP_DAYS) {
            throw new IllegalArgumentException("A trip cannot be longer than " + MAX_TRIP_DAYS + " days");
        }
        if (!Double.isFinite(trip.getEstimatedCost()) || trip.getEstimatedCost() <= 0) {
            throw new IllegalArgumentException("Estimated cost must be a number greater than 0");
        }
        if (trip.getPurpose() == null || trip.getPurpose().isBlank()) {
            throw new IllegalArgumentException("The purpose of the trip is required");
        }
        // the requester may not be on a pending or approved leave on any day of the trip
        DateConflicts.check(repository, trip.getRequester(), trip.getStartDate(), trip.getEndDate(), false);
    }

    /** Hook override: "  berlin " -> "Berlin" (Locale.ROOT, so the result does not depend on the machine). */
    @Override
    protected void enrich(ApprovalRequest r) {
        TravelRequest trip = (TravelRequest) r;
        String d = trip.getDestination().trim();
        trip.setDestination(d.substring(0, 1).toUpperCase(Locale.ROOT) + d.substring(1));
    }

    /** DepartmentManager (5,000 TL) -> FinanceManager (20,000 TL) -> GeneralManager. */
    @Override
    protected Approver buildChain(ApprovalRequest r) {
        Approver head = new DepartmentManager();
        head.setNext(new FinanceManager())
            .setNext(new GeneralManager());
        return head;
    }
}
