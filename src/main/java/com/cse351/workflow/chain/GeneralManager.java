package com.cse351.workflow.chain;

import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.Role;

import java.util.Map;

/** Chain of Responsibility: ConcreteHandler. Last level of every chain, no limit. */
public class GeneralManager extends Approver {

    public GeneralManager() {
        super(Map.of(
                RequestType.LEAVE, Double.MAX_VALUE,
                RequestType.EXPENSE, Double.MAX_VALUE,
                RequestType.TRAVEL, Double.MAX_VALUE));
    }

    @Override
    public Role getRole() { return Role.GENERAL_MANAGER; }
}
