package com.cse351.workflow.processor;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.chain.DepartmentManager;
import com.cse351.workflow.chain.FinanceManager;
import com.cse351.workflow.chain.GeneralManager;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;

import java.util.Locale;

/** Template Method: ConcreteClass for expense requests. */
public class ExpenseRequestProcessor extends RequestProcessor {

    @Override
    protected void validate(ApprovalRequest r) {
        if (!(r instanceof ExpenseRequest expense)) {
            throw new IllegalArgumentException("ExpenseRequestProcessor can only process expense requests");
        }
        // isFinite also rejects NaN and Infinity (the CLI parses "NaN" as a number)
        if (!Double.isFinite(expense.getAmount()) || expense.getAmount() <= 0) {
            throw new IllegalArgumentException("Amount must be a number greater than 0");
        }
        if (!expense.hasReceipt()) {
            throw new IllegalArgumentException("A receipt is required for expense requests");
        }
    }

    /**
     * Hook override: an empty category becomes GENERAL, others are upper-cased.
     * Locale.ROOT: with the Turkish default locale "training" would get dotted capital I's (U+0130).
     */
    @Override
    protected void enrich(ApprovalRequest r) {
        ExpenseRequest expense = (ExpenseRequest) r;
        String category = expense.getCategory();
        expense.setCategory(category == null || category.isBlank() ? "GENERAL" : category.trim().toUpperCase(Locale.ROOT));
    }

    @Override
    protected Approver buildChain(ApprovalRequest r) {
        Approver head = new DepartmentManager();
        head.setNext(new FinanceManager())
            .setNext(new GeneralManager());
        return head;
    }
}
