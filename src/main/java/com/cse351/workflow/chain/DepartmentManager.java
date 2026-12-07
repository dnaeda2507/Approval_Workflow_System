package com.cse351.workflow.chain;

import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.Role;

import java.util.Map;

/** Chain of Responsibility: ConcreteHandler. First level of every chain. Limits: 2 days, 1,000 TL, 5,000 TL travel. */
public class DepartmentManager extends Approver {

    public DepartmentManager() {
        super(Map.of(
                RequestType.LEAVE, 2.0,
                RequestType.EXPENSE, 1_000.0,
                RequestType.TRAVEL, 5_000.0));
    }

    @Override
    public Role getRole() { return Role.DEPARTMENT_MANAGER; }
}
