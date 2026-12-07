package com.cse351.workflow.chain;

import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.Role;

import java.util.Map;

/** Chain of Responsibility: ConcreteHandler. Expense and travel chains. Limits: 10,000 TL, 20,000 TL travel. */
public class FinanceManager extends Approver {

    public FinanceManager() {
        super(Map.of(
                RequestType.EXPENSE, 10_000.0,
                RequestType.TRAVEL, 20_000.0));
    }

    @Override
    public Role getRole() { return Role.FINANCE_MANAGER; }
}
