package com.approval.chain;

import com.approval.model.RequestType;
import com.approval.model.Role;

/**
 * Chain of Responsibility: ConcreteHandler. Only in the LEAVE chain.
 * Approves leave up to 7 days. It has no expense limit, because it never handles expenses.
 */
public class HRManager extends Approver {

    public HRManager() {
        limits.put(RequestType.LEAVE, 7.0);
    }

    @Override
    public Role getRole() {
        return Role.HR_MANAGER;
    }
}
