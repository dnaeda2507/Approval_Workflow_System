package com.approval.model;

/** A user of the system (requester or approver). Data holder, no pattern role. */
public class Employee {

    private final String id;
    private final String name;
    private final Role role;
    private int remainingLeaveDays;

    public Employee(String id, String name, Role role, int remainingLeaveDays) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.remainingLeaveDays = remainingLeaveDays;
    }

    public String getId() { return id; }

    public String getName() { return name; }

    public Role getRole() { return role; }

    public int getRemainingLeaveDays() { return remainingLeaveDays; }

    public void setRemainingLeaveDays(int remainingLeaveDays) {
        this.remainingLeaveDays = remainingLeaveDays;
    }

    @Override
    public String toString() {
        return name + " (" + role + ")";
    }
}
