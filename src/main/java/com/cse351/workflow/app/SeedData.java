package com.cse351.workflow.app;

import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.Role;

import java.util.List;

/**
 * The ready-made users. Every call returns NEW objects, so tests do not share leave balances.
 * Turkish letters in the names are written as unicode escapes, so the file compiles
 * correctly even when javac is run without "-encoding UTF-8" (e.g. on Windows).
 */
public final class SeedData {

    private SeedData() { }

    public static List<Employee> employees() {
        return List.of(
                new Employee("U1", "An\u0131l Ye\u015fil", Role.EMPLOYEE, 14),
                new Employee("U2", "Bar\u0131\u015f Doruk Ba\u015faran", Role.DEPARTMENT_MANAGER, 14),
                new Employee("U3", "Eda Dana", Role.HR_MANAGER, 14),
                new Employee("U4", "Alp Bora Emirze", Role.FINANCE_MANAGER, 14),
                new Employee("U5", "Alper Bilge", Role.GENERAL_MANAGER, 14));
    }

    /** The (first) user with the given role in the list. */
    public static Employee withRole(List<Employee> employees, Role role) {
        return employees.stream()
                .filter(e -> e.getRole() == role)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No user with role " + role));
    }
}
