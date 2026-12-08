package com.cse351.workflow.factory;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.processor.ExpenseRequestProcessor;
import com.cse351.workflow.processor.RequestProcessor;
import com.cse351.workflow.service.RequestRepository;

/** Abstract Factory: ConcreteFactory for the expense family (ExpenseRequest + ExpenseRequestProcessor). */
public class ExpenseRequestFactory implements RequestFactory {

    @Override
    public RequestType getType() { return RequestType.EXPENSE; }

    @Override
    public ApprovalRequest createRequest(Employee requester, RequestForm form) {
        if (form == null || form.type() != RequestType.EXPENSE) {
            throw new IllegalArgumentException("ExpenseRequestFactory needs an expense form");
        }
        return new ExpenseRequest(requester, form.amount(), form.category(), form.hasReceipt());
    }

    @Override
    public RequestProcessor createProcessor(RequestRepository repository) {
        return new ExpenseRequestProcessor();
    }
}
