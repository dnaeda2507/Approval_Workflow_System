package com.cse351.workflow.chain;

import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.Role;

import java.util.Map;

/**
 * Chain of Responsibility: ConcreteHandler. Leave chains only.
 * Limit: 7 working days for annual / unpaid leave; no limit at the end of the sick-leave chain.
 */
public class HRManager extends Approver {

    public HRManager() {
        this(7.0);
    }

    /** @param leaveLimit the most working days this HR level may approve alone */
    public HRManager(double leaveLimit) {
        super(Map.of(RequestType.LEAVE, leaveLimit));
    }

    @Override
    public Role getRole() { return Role.HR_MANAGER; }
}
