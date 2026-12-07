package com.cse351.workflow.model;

/** Roles of the users. An approver level only accepts a user with its role. */
public enum Role {
    EMPLOYEE,
    DEPARTMENT_MANAGER,
    HR_MANAGER,
    FINANCE_MANAGER,
    GENERAL_MANAGER
}
