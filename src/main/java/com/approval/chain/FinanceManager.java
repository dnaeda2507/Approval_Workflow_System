package com.approval.chain;

import com.approval.model.RequestType;
import com.approval.model.Role;

/**
 * Chain of Responsibility: ConcreteHandler. Only in the EXPENSE chain.
 * Approves expenses up to 10,000 TL. It has no leave limit, because it never handles leave.
 */
public class FinanceManager extends Approver {

    public FinanceManager() {
        limits.put(RequestType.EXPENSE, 10_000.0);
    }

    @Override
    public Role getRole() {
        return Role.FINANCE_MANAGER;
    }
}
