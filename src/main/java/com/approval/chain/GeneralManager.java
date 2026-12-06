package com.approval.chain;

import com.approval.model.RequestType;
import com.approval.model.Role;

/**
 * Chain of Responsibility: ConcreteHandler. Last level of BOTH chains, no limit.
 * Handles the requests that are too big for the levels below.
 */
public class GeneralManager extends Approver {

    public GeneralManager() {
        limits.put(RequestType.EXPENSE, Double.POSITIVE_INFINITY);
        limits.put(RequestType.LEAVE, Double.POSITIVE_INFINITY);
    }

    @Override
    public Role getRole() {
        return Role.GENERAL_MANAGER;
    }
}
