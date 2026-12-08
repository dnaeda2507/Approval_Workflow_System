package com.cse351.workflow;

import com.cse351.workflow.app.AppContext;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.EventType;
import com.cse351.workflow.model.LeaveRequest;
import com.cse351.workflow.model.LeaveType;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.notification.Delivery;
import com.cse351.workflow.observer.Notification;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** Shared helpers: a fresh application with every delivered notification collected in a list. */
final class TestSupport {

    final List<Delivery> deliveries = new ArrayList<>();
    final AppContext ctx = AppContext.create(deliveries::add);

    final Employee anil = ctx.user(Role.EMPLOYEE);
    final Employee baris = ctx.user(Role.DEPARTMENT_MANAGER);
    final Employee eda = ctx.user(Role.HR_MANAGER);
    final Employee alpBora = ctx.user(Role.FINANCE_MANAGER);
    final Employee alper = ctx.user(Role.GENERAL_MANAGER);

    /** Each new leave starts in a later week, so leaves made by one test never overlap. */
    private int weekOffset = 1;

    static LocalDate nextMonday() {
        return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    /** Annual leave of exactly the given number of working days. */
    LeaveRequest leave(Employee who, int workingDays) {
        return leave(who, LeaveType.ANNUAL, workingDays);
    }

    LeaveRequest leave(Employee who, LeaveType type, int workingDays) {
        LocalDate start = nextMonday().plusWeeks(weekOffset);
        LocalDate end = start;
        int counted = 1;
        while (counted < workingDays) {
            end = end.plusDays(1);
            if (end.getDayOfWeek() != DayOfWeek.SATURDAY && end.getDayOfWeek() != DayOfWeek.SUNDAY) {
                counted++;
            }
        }
        weekOffset += workingDays / 5 + 2;
        return new LeaveRequest(who, type, start, end, "test");
    }

    List<Notification> notifications() {
        return deliveries.stream().map(Delivery::notification).toList();
    }

    /** True if 'to' received a notification of the given type. */
    boolean notified(Employee to, EventType type) {
        return notifications().stream()
                .anyMatch(n -> n.to().getId().equals(to.getId()) && n.event().getType() == type);
    }
}
