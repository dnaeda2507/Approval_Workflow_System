package com.cse351.workflow.model;

/** An expense (masraf) request. Approval value = amount in TL. */
public class ExpenseRequest extends ApprovalRequest {
    private final double amount;
    private String category;
    private final boolean hasReceipt;

    public ExpenseRequest(Employee requester, double amount, String category, boolean hasReceipt) {
        super(requester);
        this.amount = amount;
        this.category = category;
        this.hasReceipt = hasReceipt;
    }

    @Override
    public RequestType getType() { return RequestType.EXPENSE; }

    @Override
    public double getApprovalValue() { return amount; }

    @Override
    public String getSummary() {
        return String.format("%,.0f TL, %s, receipt: %s", amount, category, hasReceipt ? "yes" : "no");
    }

    public double getAmount() { return amount; }
    public String getCategory() { return category; }

    /** Used by ExpenseRequestProcessor.enrich() to normalise the category. */
    public void setCategory(String category) { this.category = category; }

    public boolean hasReceipt() { return hasReceipt; }
}
