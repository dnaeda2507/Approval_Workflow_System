package com.cse351.workflow.model;

import java.time.LocalDate;

/** A business trip (seyahat) request. Approval value = estimated cost in TL. */
public class TravelRequest extends ApprovalRequest {
    private String destination;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final double estimatedCost;
    private final String purpose;

    public TravelRequest(Employee requester, String destination, LocalDate startDate,
                         LocalDate endDate, double estimatedCost, String purpose) {
        super(requester);
        this.destination = destination;
        this.startDate = startDate;
        this.endDate = endDate;
        this.estimatedCost = estimatedCost;
        this.purpose = purpose;
    }

    @Override
    public RequestType getType() { return RequestType.TRAVEL; }

    @Override
    public double getApprovalValue() { return estimatedCost; }

    @Override
    public String getSummary() {
        return String.format("%s, %s -> %s, %,.0f TL (%s)", destination, startDate, endDate, estimatedCost, purpose);
    }

    public String getDestination() { return destination; }

    /** Used by TravelRequestProcessor.enrich() to tidy the destination. */
    public void setDestination(String destination) { this.destination = destination; }

    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public double getEstimatedCost() { return estimatedCost; }
    public String getPurpose() { return purpose; }
}
