package com.approval.chain;

import com.approval.model.RequestType;
import com.approval.model.Role;

/**
 * Chain of Responsibility: ConcreteHandler. First level of BOTH chains.
 * Approves expenses up to 1,000 TL and leave up to 2 days.
 */
public class DepartmentManager extends Approver {

    public DepartmentManager() {
        limits.put(RequestType.EXPENSE, 1_000.0);
        limits.put(RequestType.LEAVE, 2.0);
    }

    @Override
    public Role getRole() {
        return Role.DEPARTMENT_MANAGER;
    }
}
