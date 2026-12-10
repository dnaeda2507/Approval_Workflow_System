# Approval Workflow System

CSE 351 Design Patterns, Term Project (Option 9).

Leave, expense and business-trip requests pass through several approval levels depending on their type and value.
Real users approve or reject them, through a Swing GUI or a command-line menu. Data is kept in memory.

## Documentation

- Design Document: [English](documentation/English%20Documentation.pdf) · [Türkçe](documentation/T%C3%BCrk%C3%A7e%20D%C3%B6k%C3%BCmentasyon.pdf)
- UML: [all diagrams (HTML, download and open in a browser)](documentation/Approval_Workflow_UML.html)
- Diagrams (PNG): [class](documentation/00_class_diagram.png) · [state machine](documentation/05_state_machine.png) · sequence:
  [Chain](documentation/01_seq_chain_of_responsibility.png), [State](documentation/02_seq_state.png),
  [Observer](documentation/03_seq_observer.png), [Template Method](documentation/04_seq_template_method.png),
  [Abstract Factory](documentation/06_seq_abstract_factory.png), [Strategy](documentation/07_seq_strategy.png)

## Build and run

Requires Java 17+ and Maven 3.8+.

```bash
mvn clean package                                          # compile, test, build the jar
java -jar target/approval-workflow-1.0-SNAPSHOT.jar        # GUI
java -jar target/approval-workflow-1.0-SNAPSHOT.jar --cli  # console menu
java -jar target/approval-workflow-1.0-SNAPSHOT.jar --demo # scripted demo
```

## Design patterns

| Pattern | Used for | Main classes |
|---|---|---|
| Chain of Responsibility | Who approves next | `Approver` and the four manager classes |
| State | Request status, blocking invalid actions | `RequestState` and the `*State` classes |
| Observer | Notifications, leave balance, audit log, GUI refresh | `RequestObserver` and its implementations |
| Template Method | Same processing steps for every request type | `RequestProcessor` and its subclasses |
| Abstract Factory | Creating a request with its matching processor | `RequestFactory` and its subclasses |
| Strategy | Notification channel (in-app, e-mail, SMS) | `NotificationChannel` and its implementations |

## Users and approval rules

Users: Anıl Yeşil (employee), Barış Doruk Başaran (department manager), Eda Dana (HR manager),
Alp Bora Emirze (finance manager), Alper Bilge (general manager).

| Request | Approval chain (limit of each level) |
|---|---|
| Expense | Department (1,000 TL) → Finance (10,000 TL) → General |
| Annual / unpaid leave | Department (2 days) → HR (7 days) → General |
| Sick leave | Department (2 days) → HR (General only for the HR manager's own) |
| Business trip | Department (5,000 TL) → Finance (20,000 TL) → General |

Nobody approves their own request, a rejection needs a reason, and only the requester can cancel.
A manager who is away can delegate to a substitute.

## AI tool usage

Described in Section 12 of the Design Document.

## Team

| Member | Student no. | Responsibility |
|---|---|---|
| Eda DANA | 20210808072 | State, Chain of Responsibility, delegation, CLI |
| Alp Bora EMİRZE | 20220808014 | Template Method, Abstract Factory, request types, demo scenario, end-to-end test |
| Anıl YEŞİL | 20230808065 | Observer, Strategy, GUI, design document |
