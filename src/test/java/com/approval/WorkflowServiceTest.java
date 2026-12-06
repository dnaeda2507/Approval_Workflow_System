package com.approval;

import com.approval.chain.DepartmentManager;
import com.approval.chain.FinanceManager;
import com.approval.chain.GeneralManager;
import com.approval.model.Employee;
import com.approval.model.RequestType;
import com.approval.model.Role;
import com.approval.service.RequestRepository;
import com.approval.service.WorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The approval side of WorkflowService (approve, listPendingFor). */
class WorkflowServiceTest {

    private final Employee ali = new Employee("e1", "Ali", Role.EMPLOYEE, 14);
    private final Employee ayse = new Employee("e2", "Ayse", Role.DEPARTMENT_MANAGER, 14);
    private final Employee mehmet = new Employee("e3", "Mehmet", Role.FINANCE_MANAGER, 14);

    private WorkflowService service;
    private FakeRequest expense;

    @BeforeEach
    void setUp() {
        RequestRepository repository = new RequestRepository();
        service = new WorkflowService(repository, Map.of(), List.of());

        DepartmentManager dept = new DepartmentManager();
        dept.setNext(new FinanceManager()).setNext(new GeneralManager());

        expense = new FakeRequest(ali, RequestType.EXPENSE, 5_000);
        expense.submit();
        expense.setCurrentApprover(dept);
        repository.save(expense);
    }

    @Test
    void approveByIdRunsTheWholeApprovalFlow() {
        service.approve("test-1", ayse);
        service.approve("test-1", mehmet);
        assertEquals("Approved", expense.getStateName());
    }

    @Test
    void pendingListShowsOnlyRequestsWaitingForThatRole() {
        assertEquals(1, service.listPendingFor(ayse).size());   // department manager's turn
        assertTrue(service.listPendingFor(mehmet).isEmpty());   // not finance's turn yet

        service.approve("test-1", ayse);                        // now it moves to finance
        assertTrue(service.listPendingFor(ayse).isEmpty());
        assertEquals(1, service.listPendingFor(mehmet).size());
    }
}
