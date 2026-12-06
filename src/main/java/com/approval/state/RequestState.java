package com.approval.state;

import com.approval.model.ApprovalRequest;
import com.approval.model.Employee;

/**
 * State pattern: State interface.
 * One method for every action a user can try on a request.
 * The request (Context) just forwards the call to its current state object.
 * Owner: K1.
 */
public interface RequestState {

    void submit(ApprovalRequest r);

    void approve(ApprovalRequest r, Employee by);

    void reject(ApprovalRequest r, Employee by, String reason);

    void cancel(ApprovalRequest r, Employee by);

    /** Human readable name, e.g. "Submitted". */
    String getName();
}
