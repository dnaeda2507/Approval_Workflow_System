package com.cse351.workflow.factory;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.processor.RequestProcessor;
import com.cse351.workflow.service.RequestRepository;

/**
 * Abstract Factory: AbstractFactory.
 *
 * Every request type is a FAMILY of objects that must match: a LeaveRequest is processed by a
 * LeaveRequestProcessor, an ExpenseRequest by an ExpenseRequestProcessor. A concrete factory
 * creates both products of one family, so a request can never get the wrong processor and
 * adding a new request type means adding one new factory (plus its two products).
 *
 * Abstract products: ApprovalRequest, RequestProcessor.
 */
public interface RequestFactory {

    /** The family this factory creates. */
    RequestType getType();

    /** Creates the request from the form. Throws IllegalArgumentException for a form of another type. */
    ApprovalRequest createRequest(Employee requester, RequestForm form);

    /** Creates the processor that handles requests of this family. */
    RequestProcessor createProcessor(RequestRepository repository);
}
