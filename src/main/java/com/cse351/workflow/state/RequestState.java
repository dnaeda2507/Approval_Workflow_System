package com.cse351.workflow.state;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;

/**
 * State pattern: State interface.
 * Each concrete state decides which actions are allowed and what the next state is.
 * Actions that are not allowed throw IllegalStateException.
 */
public interface RequestState {
    void submit(ApprovalRequest r);
    void approve(ApprovalRequest r, Employee by);
    void reject(ApprovalRequest r, Employee by, String reason);
    void cancel(ApprovalRequest r, Employee by);
    String getName();
}
