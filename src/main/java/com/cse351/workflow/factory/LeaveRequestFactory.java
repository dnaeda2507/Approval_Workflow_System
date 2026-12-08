package com.cse351.workflow.factory;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.processor.LeaveRequestProcessor;
import com.cse351.workflow.processor.RequestProcessor;
import com.cse351.workflow.service.RequestRepository;

/** Abstract Factory: ConcreteFactory for the leave family (LeaveRequest + LeaveRequestProcessor). */
public class LeaveRequestFactory implements RequestFactory {

    @Override
    public RequestType getType() { return RequestType.LEAVE; }

    @Override
    public ApprovalRequest createRequest(Employee requester, RequestForm form) {
        if (form == null || form.type() != RequestType.LEAVE) {
            throw new IllegalArgumentException("LeaveRequestFactory needs a leave form");
        }
        return new LeaveRequest(requester, form.leaveType(), form.startDate(), form.endDate(), form.reason());
    }

    @Override
    public RequestProcessor createProcessor(RequestRepository repository) {
        return new LeaveRequestProcessor(repository);   // needs the repository for the overlap check
    }
}
