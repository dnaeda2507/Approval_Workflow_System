package com.cse351.workflow.factory;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.TravelRequest;
import com.cse351.workflow.processor.RequestProcessor;
import com.cse351.workflow.processor.TravelRequestProcessor;
import com.cse351.workflow.service.RequestRepository;

/**
 * Abstract Factory: ConcreteFactory for the travel family (TravelRequest + TravelRequestProcessor).
 * Adding this request type needed this factory and its two products; the other families,
 * the states, the observers and the user-interface flow did not change.
 */
public class TravelRequestFactory implements RequestFactory {

    @Override
    public RequestType getType() { return RequestType.TRAVEL; }

    @Override
    public ApprovalRequest createRequest(Employee requester, RequestForm form) {
        if (form == null || form.type() != RequestType.TRAVEL) {
            throw new IllegalArgumentException("TravelRequestFactory needs a travel form");
        }
        return new TravelRequest(requester, form.destination(), form.startDate(), form.endDate(),
                form.amount(), form.reason());
    }

    @Override
    public RequestProcessor createProcessor(RequestRepository repository) {
        return new TravelRequestProcessor(repository);   // needs the repository for the leave overlap check
    }
}
