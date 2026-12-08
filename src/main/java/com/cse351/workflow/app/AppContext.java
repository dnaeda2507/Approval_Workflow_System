package com.cse351.workflow.app;

import com.cse351.workflow.factory.ExpenseRequestFactory;
import com.cse351.workflow.factory.LeaveRequestFactory;
import com.cse351.workflow.factory.RequestFactory;
import com.cse351.workflow.factory.RequestForm;
import com.cse351.workflow.factory.TravelRequestFactory;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.RequestType;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.notification.Delivery;
import com.cse351.workflow.notification.NotificationCenter;
import com.cse351.workflow.notification.NotificationDispatcher;
import com.cse351.workflow.observer.ApproverNotifier;
import com.cse351.workflow.observer.AuditLogger;
import com.cse351.workflow.observer.EmployeeNotifier;
import com.cse351.workflow.observer.LeaveBalanceUpdater;
import com.cse351.workflow.observer.RequestObserver;
import com.cse351.workflow.processor.RequestProcessor;
import com.cse351.workflow.service.RequestRepository;
import com.cse351.workflow.service.WorkflowService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Wires the application together. The CLI and the GUI both use this, so they share
 * exactly the same factories, processors, chains, states, observers and channels;
 * only the output differs.
 */
public class AppContext {

    private final List<Employee> employees;
    private final Map<RequestType, RequestFactory> factories;
    private final WorkflowService service;
    private final AuditLogger auditLogger;
    private final NotificationCenter inbox;
    private final NotificationDispatcher dispatcher;

    private AppContext(List<Employee> employees, Map<RequestType, RequestFactory> factories,
                       WorkflowService service, AuditLogger auditLogger,
                       NotificationCenter inbox, NotificationDispatcher dispatcher) {
        this.employees = employees;
        this.factories = factories;
        this.service = service;
        this.auditLogger = auditLogger;
        this.inbox = inbox;
        this.dispatcher = dispatcher;
    }

    /**
     * @param deliveryOut where delivered notifications go (console in the CLI, panel in the GUI)
     * @param uiObservers extra observers of the user interface (e.g. GuiNotifier); notified last
     */
    public static AppContext create(Consumer<Delivery> deliveryOut, RequestObserver... uiObservers) {
        List<Employee> employees = SeedData.employees();
        RequestRepository repository = new RequestRepository();

        // Abstract Factory: one factory per request family; the processors come from them too
        Map<RequestType, RequestFactory> factories = new EnumMap<>(RequestType.class);
        factories.put(RequestType.LEAVE, new LeaveRequestFactory());
        factories.put(RequestType.EXPENSE, new ExpenseRequestFactory());
        factories.put(RequestType.TRAVEL, new TravelRequestFactory());
        Map<RequestType, RequestProcessor> processors = new EnumMap<>(RequestType.class);
        factories.forEach((type, factory) -> processors.put(type, factory.createProcessor(repository)));

        // Strategy: notifications go through the channel each user chose
        NotificationCenter inbox = new NotificationCenter();
        NotificationDispatcher dispatcher = new NotificationDispatcher(inbox, deliveryOut);

        // Observer: the order is fixed - balance first, then notifications, audit, user interface
        AuditLogger auditLogger = new AuditLogger();
        List<RequestObserver> observers = new ArrayList<>();
        observers.add(new LeaveBalanceUpdater());
        observers.add(new EmployeeNotifier(dispatcher));
        observers.add(new ApproverNotifier(employees, dispatcher));
        observers.add(auditLogger);
        observers.addAll(Arrays.asList(uiObservers));

        WorkflowService service = new WorkflowService(repository, processors, observers);
        return new AppContext(employees, factories, service, auditLogger, inbox, dispatcher);
    }

    /** Creates a request from a form with the factory of its family. */
    public ApprovalRequest createRequest(Employee requester, RequestForm form) {
        if (requester == null || form == null) {
            throw new IllegalArgumentException("A user and a form are required");
        }
        return factories.get(form.type()).createRequest(requester, form);
    }

    public List<Employee> getEmployees() { return employees; }
    public WorkflowService getService() { return service; }
    public AuditLogger getAuditLogger() { return auditLogger; }
    public NotificationCenter getInbox() { return inbox; }
    public NotificationDispatcher getDispatcher() { return dispatcher; }

    /** The ready-made user with this role. */
    public Employee user(Role role) { return SeedData.withRole(employees, role); }
}
