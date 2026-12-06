package com.approval;

import com.approval.chain.Approver;
import com.approval.chain.DepartmentManager;
import com.approval.chain.FinanceManager;
import com.approval.chain.GeneralManager;
import com.approval.chain.HRManager;
import com.approval.model.Employee;
import com.approval.model.RequestType;
import com.approval.model.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Chain of Responsibility: who must approve next? */
class ChainOfResponsibilityTest {

    private final Employee ali = new Employee("e1", "Ali", Role.EMPLOYEE, 14);
    private final Employee ayse = new Employee("e2", "Ayse", Role.DEPARTMENT_MANAGER, 14);
    private final Employee mehmet = new Employee("e3", "Mehmet", Role.FINANCE_MANAGER, 14);

    @Test
    void requestWithinLimitEndsTheChain() {
        DepartmentManager dept = new DepartmentManager();
        FakeRequest small = new FakeRequest(ali, RequestType.EXPENSE, 500);
        assertNull(dept.handle(small, ayse));              // null = chain ends here
    }

    @Test
    void requestOverLimitIsPassedToTheNextLevel() {
        DepartmentManager dept = new DepartmentManager();
        FinanceManager finance = new FinanceManager();
        dept.setNext(finance).setNext(new GeneralManager());

        FakeRequest big = new FakeRequest(ali, RequestType.EXPENSE, 5_000);
        Approver next = dept.handle(big, ayse);
        assertSame(finance, next);
        assertNull(finance.handle(big, mehmet));           // 5,000 <= 10,000: General is never asked
    }

    @Test
    void wrongRoleCannotApproveAtThisLevel() {
        FinanceManager finance = new FinanceManager();
        FakeRequest req = new FakeRequest(ali, RequestType.EXPENSE, 5_000);
        assertThrows(IllegalStateException.class, () -> finance.handle(req, ayse));
    }

    @Test
    void leaveChainGoesThroughHrAndCountsDaysNotMoney() {
        DepartmentManager dept = new DepartmentManager();
        HRManager hr = new HRManager();
        dept.setNext(hr).setNext(new GeneralManager());

        FakeRequest oneDay = new FakeRequest(ali, RequestType.LEAVE, 1);
        FakeRequest fiveDays = new FakeRequest(ali, RequestType.LEAVE, 5);
        assertNull(dept.handle(oneDay, ayse));             // 1 <= 2 days: one approval is enough
        assertSame(hr, dept.handle(fiveDays, ayse));       // 5 > 2 days: HR must approve too
    }
}
