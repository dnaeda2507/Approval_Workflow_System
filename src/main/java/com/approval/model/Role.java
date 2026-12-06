package com.approval.model;

/** Roles of users. Each approver level in the chain matches one role. */
public enum Role {
    EMPLOYEE,
    DEPARTMENT_MANAGER,
    HR_MANAGER,
    FINANCE_MANAGER,
    GENERAL_MANAGER
}
