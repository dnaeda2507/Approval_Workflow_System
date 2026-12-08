package com.cse351.workflow.gui;

import com.cse351.workflow.app.AppContext;
import com.cse351.workflow.app.DemoScenario;
import com.cse351.workflow.factory.RequestForm;
import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.Employee;
import com.cse351.workflow.model.EventType;
import com.cse351.workflow.model.RequestEvent;
import com.cse351.workflow.model.Role;
import com.cse351.workflow.notification.Delivery;
import com.cse351.workflow.notification.NotificationChannel;
import com.cse351.workflow.service.Delegation;
import com.cse351.workflow.service.WorkflowService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Main window of the graphical interface. It uses the same AppContext as the CLI.
 *
 *  +--------------------------------------------------------------------+
 *  | header: user switch, notification channel, delegation, demo        |
 *  +-------------+--------------------------------+---------------------+
 *  | New request | tabs: Waiting for my approval  | Notifications       |
 *  | (forms)     |       My requests / All        | (Observer) /        |
 *  |             +--------------------------------+ Audit log           |
 *  |             | Request details + buttons      |                     |
 *  +-------------+--------------------------------+---------------------+
 *  | status bar                                                         |
 *  +--------------------------------------------------------------------+
 */
@SuppressWarnings("serial")   // Swing components are never serialized in this application
public final class MainWindow extends JFrame {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * One card in the notification list. Every card belongs to exactly one user ('owner'):
     * the recipient of a notification, or the user who caused an error / ran the demo.
     * Only the logged-in user's cards are shown.
     */
    private record Notice(String time, Employee owner, String title, String detail, Color color) { }

    private final AppContext ctx;
    private final WorkflowService service;

    private final JComboBox<Employee> userBox;
    private final JComboBox<NotificationChannel> channelBox;
    private final JButton delegationButton = new JButton();
    private boolean updatingChannelBox;   // ignore change events while the box is set by code
    private final JTabbedPane requestTabs = new JTabbedPane();
    private final List<RequestTableModel> models = new ArrayList<>();
    private final List<JTable> tables = new ArrayList<>();
    private final RequestDetailPanel detailPanel;

    private final List<Notice> allNotices = new ArrayList<>();
    private final DefaultListModel<Notice> shownNotices = new DefaultListModel<>();
    private final JList<Notice> noticeList = new JList<>(shownNotices);
    private final JLabel privacyHint = new JLabel("Only your own notifications are shown");
    private final JTextArea auditArea = new JTextArea();
    private final JLabel statusBar = new JLabel();

    public MainWindow() {
        super("Approval Workflow System");

        // Same observers as the CLI; notifications go to the panel, and the window itself
        // is an extra observer (GuiNotifier) that refreshes the tables on every event.
        this.ctx = AppContext.create(this::onDelivery, new GuiNotifier(this::onRequestEvent));
        this.service = ctx.getService();
        this.userBox = new JComboBox<>(ctx.getEmployees().toArray(new Employee[0]));
        this.channelBox = new JComboBox<>(ctx.getDispatcher().getChannels().toArray(new NotificationChannel[0]));
        this.detailPanel = new RequestDetailPanel(this::approve, this::reject, this::cancel);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        setSize(1360, 820);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);
        refreshAll();
    }

    /** Starts the GUI on the Swing Event Dispatch Thread. */
    public static void launch() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception ignored) {
                // keep the default look and feel
            }
            new MainWindow().setVisible(true);
        });
    }

    private Employee currentUser() {
        return (Employee) userBox.getSelectedItem();
    }

    // ======================= layout =======================

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("<html><font size=+1><b>Approval Workflow System</b></font>"
                + "&nbsp;&nbsp;<font color='#AAB4C8'>CSE 351 \u00b7 Design Patterns</font></html>");
        title.setForeground(Theme.HEADER_FG);
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JLabel userLabel = new JLabel("Logged in as");
        userLabel.setForeground(Theme.HEADER_SUB);
        right.add(userLabel);
        userBox.setRenderer(new UserRenderer());
        userBox.addActionListener(e -> { refreshAll(); refreshNotices(); });
        right.add(userBox);

        // Strategy: the current user's notification channel
        JLabel channelLabel = new JLabel("Notify me via");
        channelLabel.setForeground(Theme.HEADER_SUB);
        right.add(channelLabel);
        channelBox.addActionListener(e -> {
            if (!updatingChannelBox) {
                ctx.getDispatcher().setChannel(currentUser(), (NotificationChannel) channelBox.getSelectedItem());
            }
        });
        right.add(channelBox);

        delegationButton.addActionListener(e -> toggleDelegation());
        right.add(delegationButton);

        JButton demo = new JButton("Run demo scenario");
        demo.addActionListener(e -> runDemo());
        right.add(demo);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JSplitPane buildBody() {
        NewRequestPanel form = new NewRequestPanel(this::submit);
        form.setPreferredSize(new Dimension(300, 0));

        addRequestTab("Waiting for my approval", () -> service.listPendingFor(currentUser()));
        addRequestTab("My requests", () -> service.listRequestsOf(currentUser()));
        addRequestTab("All requests", service::listAll);
        requestTabs.addChangeListener(e -> showSelectionOfActiveTab());

        JPanel tablePanel = new JPanel(new BorderLayout());
        Theme.titled(tablePanel, "Requests", "status column = current State");
        tablePanel.add(requestTabs, BorderLayout.CENTER);

        JSplitPane center = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tablePanel, detailPanel);
        center.setResizeWeight(0.5);
        center.setDividerLocation(330);
        center.setBorder(null);

        JSplitPane right = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, center, buildSidePanel());
        right.setResizeWeight(1.0);
        right.setDividerLocation(1360 - 300 - 370);
        right.setBorder(null);

        JSplitPane body = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, form, right);
        body.setDividerLocation(300);
        body.setBorder(null);
        return body;
    }

    private void addRequestTab(String title, java.util.function.Supplier<List<ApprovalRequest>> source) {
        RequestTableModel model = new RequestTableModel(source);
        JTable t = new JTable(model);
        t.setRowHeight(26);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[][] widths = {{0, 60, 70}, {1, 70, 80}, {2, 70, 90}, {4, 95, 105}, {5, 175, 190}, {6, 70, 80}};
        for (int[] w : widths) {
            t.getColumnModel().getColumn(w[0]).setMinWidth(w[1]);
            t.getColumnModel().getColumn(w[0]).setMaxWidth(w[2]);
        }
        t.getColumnModel().getColumn(RequestTableModel.STATUS_COLUMN).setCellRenderer(new StatusRenderer());
        t.getSelectionModel().addListSelectionListener(e -> {
            int row = t.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0) {
                detailPanel.showRequest(model.getRequestAt(row));
            }
        });
        models.add(model);
        tables.add(t);
        requestTabs.addTab(title, new JScrollPane(t));
    }

    private JTabbedPane buildSidePanel() {
        noticeList.setCellRenderer(new NoticeRenderer());
        noticeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel noticePanel = new JPanel(new BorderLayout());
        Theme.titled(noticePanel, "My Notifications", "Observer + Strategy");
        noticePanel.add(new JScrollPane(noticeList,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER), BorderLayout.CENTER);
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> {   // removes only the logged-in user's cards
            Employee me = currentUser();
            allNotices.removeIf(n -> n.owner().getId().equals(me.getId()));
            refreshNotices();
        });
        privacyHint.setForeground(Theme.HINT);
        JPanel south = new JPanel(new BorderLayout());
        south.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        south.add(privacyHint, BorderLayout.WEST);
        south.add(clear, BorderLayout.EAST);
        noticePanel.add(south, BorderLayout.SOUTH);

        auditArea.setEditable(false);
        auditArea.setLineWrap(true);
        auditArea.setWrapStyleWord(true);
        auditArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        JPanel auditPanel = new JPanel(new BorderLayout());
        Theme.titled(auditPanel, "Audit Log", "AuditLogger observer");
        auditPanel.add(new JScrollPane(auditArea), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("My notifications", noticePanel);
        tabs.addTab("Audit log", auditPanel);
        tabs.setPreferredSize(new Dimension(370, 0));
        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xD0D5DD)),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)));
        statusBar.setForeground(Theme.GRAY);
        bar.add(statusBar, BorderLayout.WEST);
        return bar;
    }

    // ======================= actions (all rules live in the patterns) =======================

    /** The form becomes a request through the factory of its family, then goes to the service. */
    private void submit(RequestForm form) {
        ApprovalRequest[] created = new ApprovalRequest[1];
        boolean ok = run("Request not submitted", () -> {
            created[0] = ctx.createRequest(currentUser(), form);
            service.submitRequest(created[0]);
        });
        if (ok) {
            requestTabs.setSelectedIndex(1);   // My requests
            select(created[0]);
        }
    }

    /** Delegation: an away manager's approvals are done by a substitute. */
    private void toggleDelegation() {
        Employee me = currentUser();
        Delegation current = service.delegationOf(me);   // also starts / ends delegations by date
        if (current != null) {
            if (!me.isAway()) {
                int answer = JOptionPane.showConfirmDialog(this,
                        "Cancel your planned delegation (" + current.period() + ")?",
                        "Planned delegation", JOptionPane.YES_NO_OPTION);
                if (answer != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            run("Cannot end delegation", () -> service.endDelegation(me));
            return;
        }
        Employee[] candidates = ctx.getEmployees().stream()
                .filter(e -> e != me && e.getRole() != Role.EMPLOYEE)
                .toArray(Employee[]::new);
        if (candidates.length == 0) {
            JOptionPane.showMessageDialog(this, "Nobody can be your substitute right now.");
            return;
        }
        Employee substitute = (Employee) JOptionPane.showInputDialog(this,
                "While you are away, who approves for " + me.getRole() + "?", "Delegate approvals",
                JOptionPane.QUESTION_MESSAGE, null, candidates, candidates[0]);
        if (substitute == null) {
            return;
        }
        String first = JOptionPane.showInputDialog(this,
                "First day of the delegation (yyyy-mm-dd).\nA later day plans it: until then you approve as usual.",
                service.today().toString());
        if (first == null) {
            return;   // dialog cancelled
        }
        LocalDate from;
        try {
            from = first.isBlank() ? service.today() : parseDate(first.trim());
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Cannot delegate", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String last = JOptionPane.showInputDialog(this,
                "Last day of the delegation (yyyy-mm-dd).\nLeave empty: until you come back.",
                from.plusDays(6).toString());
        if (last == null) {
            return;   // dialog cancelled
        }
        run("Cannot delegate", () -> service.startDelegation(me, substitute, from,
                last.isBlank() ? null : parseDate(last.trim())));
    }

    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Please use the format yyyy-mm-dd");
        }
    }

    private void approve(ApprovalRequest r) {
        run("Cannot approve", () -> service.approve(r.getId(), currentUser()));
        detailPanel.showRequest(r);
    }

    private void reject(ApprovalRequest r) {
        String reason = JOptionPane.showInputDialog(this, "Reason for rejecting " + r.getId() + ":",
                "Reject request", JOptionPane.QUESTION_MESSAGE);
        if (reason != null) {
            run("Cannot reject", () -> service.reject(r.getId(), currentUser(), reason));
            detailPanel.showRequest(r);
        }
    }

    private void cancel(ApprovalRequest r) {
        run("Cannot cancel", () -> service.cancelRequest(r.getId(), currentUser()));
        detailPanel.showRequest(r);
    }

    /** Runs an action; errors from the State / Chain / Template Method classes are shown in a dialog. */
    private boolean run(String errorTitle, Runnable action) {
        try {
            action.run();
            return true;
        } catch (IllegalStateException | IllegalArgumentException ex) {
            addNotice(currentUser(), errorTitle, ex.getMessage(), Theme.RED);
            JOptionPane.showMessageDialog(this, ex.getMessage(), errorTitle, JOptionPane.WARNING_MESSAGE);
            return false;
        } finally {
            refreshAll();
        }
    }

    /** The demo's narration belongs to the user who started it; notifications go to their recipients. */
    private void runDemo() {
        Employee me = currentUser();
        try {
            runDemoSteps(me);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            addNotice(me, "Demo stopped", ex.getMessage(), Theme.RED);
        }
        refreshAll();
    }

    private void runDemoSteps(Employee me) {
        DemoScenario.run(ctx, line -> {
            if (line.startsWith("#")) {
                addNotice(me, "Demo step", line.substring(1), Theme.HEADER_BG);
            } else if (line.startsWith("!Error")) {
                addNotice(me, "Blocked (expected)", line.substring(8), Theme.RED);
            } else {
                addNotice(me, "Demo", line.substring(1), Theme.GRAY);
            }
        });
    }

    // ======================= Observer callbacks =======================

    /** Messages from EmployeeNotifier / ApproverNotifier, after the user's channel (Strategy) delivered them. */
    private void onDelivery(Delivery d) {
        EventType type = d.notification().event().getType();
        Color color = switch (type) {
            case SUBMITTED -> Theme.BLUE;
            case FORWARDED -> Theme.AMBER;
            case APPROVED -> Theme.GREEN;
            case REJECTED -> Theme.RED;
            case CANCELLED -> Theme.GRAY;
        };
        Employee to = d.notification().to();
        addNotice(to, type + " \u00B7 via " + d.channel(), d.text(), color);
    }

    /** Called by GuiNotifier on every request event: refresh what is on screen. */
    private void onRequestEvent(RequestEvent e) {
        refreshAll();
    }

    // ======================= refresh helpers =======================

    private void addNotice(Employee owner, String title, String detail, Color color) {
        allNotices.add(new Notice(LocalTime.now().format(TIME), owner, title, detail, color));
        refreshNotices();
    }

    /** Shows only the logged-in user's cards; what is shown counts as read. */
    private void refreshNotices() {
        Employee me = currentUser();
        shownNotices.clear();
        for (Notice n : allNotices) {
            if (n.owner().getId().equals(me.getId())) {
                shownNotices.addElement(n);
            }
        }
        if (!shownNotices.isEmpty()) {
            noticeList.ensureIndexIsVisible(shownNotices.size() - 1);
        }
        ctx.getInbox().markAllRead(me);
        userBox.repaint();   // the other users' "new" counters
        updateStatus();
    }

    private void refreshAll() {
        ApprovalRequest shown = detailPanel.getCurrent();
        for (RequestTableModel m : models) {
            m.refresh();
        }
        requestTabs.setTitleAt(0, "Waiting for my approval (" + models.get(0).getRowCount() + ")");
        requestTabs.setTitleAt(1, "My requests (" + models.get(1).getRowCount() + ")");
        requestTabs.setTitleAt(2, "All requests (" + models.get(2).getRowCount() + ")");
        if (shown != null) {
            select(shown);
        }
        auditArea.setText(String.join("\n", ctx.getAuditLogger().getEntries()));

        updateStatus();
    }

    /** Status bar, delegation button and channel box for the current user. */
    private void updateStatus() {
        Employee me = currentUser();
        String delegation = "";
        Delegation d = service.delegationOf(me);   // also starts / ends delegations by date
        if (d != null && me.isAway()) {
            delegation = "   \u00B7   AWAY" + (d.until() == null ? "" : " until " + d.until())
                    + ", substitute: " + d.substitute().getName();
        } else if (d != null) {
            delegation = "   \u00B7   leave planned " + d.period() + ", substitute: " + d.substitute().getName();
            if (!me.getActingRoles().isEmpty()) {
                delegation += "   \u00B7   acting for " + me.getActingRoles();
            }
        } else if (!me.getActingRoles().isEmpty()) {
            delegation = "   \u00B7   acting for " + me.getActingRoles();
        }
        for (Delegation planned : service.plannedSubstitutionsOf(me)) {
            delegation += "   \u00B7   will act for " + planned.absent().getRole() + " " + planned.period();
        }
        statusBar.setText("Logged in as " + me + "   \u00B7   leave days left: " + me.getRemainingLeaveDays()
                + "   \u00B7   waiting for you: " + models.get(0).getRowCount()
                + delegation);

        delegationButton.setText(me.isAway() ? "I am back" : d != null ? "Cancel planned leave" : "I am away...");
        delegationButton.setEnabled(me.getRole() != Role.EMPLOYEE);
        updatingChannelBox = true;
        channelBox.setSelectedItem(ctx.getDispatcher().channelOf(me));
        updatingChannelBox = false;
    }

    /** Selects the request in the active tab if it is listed there, and shows its details. */
    private void select(ApprovalRequest r) {
        int tab = requestTabs.getSelectedIndex();
        int row = models.get(tab).indexOf(r.getId());
        if (row >= 0) {
            tables.get(tab).setRowSelectionInterval(row, row);
            tables.get(tab).scrollRectToVisible(tables.get(tab).getCellRect(row, 0, true));
        }
        detailPanel.showRequest(r);
    }

    private void showSelectionOfActiveTab() {
        int tab = requestTabs.getSelectedIndex();
        int row = tables.get(tab).getSelectedRow();
        if (row >= 0) {
            detailPanel.showRequest(models.get(tab).getRequestAt(row));
        }
    }

    // ======================= renderers =======================

    /** Colors the Status column according to the request's current State. */
    @SuppressWarnings("serial")   // Swing components are never serialized in this application
    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                       boolean focus, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            String status = String.valueOf(value);
            l.setHorizontalAlignment(CENTER);
            l.setFont(l.getFont().deriveFont(Font.BOLD));
            if (!selected) {
                l.setForeground(Theme.statusFg(status));
                l.setBackground(Theme.statusBg(status));
            }
            return l;
        }
    }

    /** User list: shows how many unread notifications the OTHER users have (counts only, no content). */
    @SuppressWarnings("serial")   // Swing components are never serialized in this application
    private final class UserRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focus) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
            if (value instanceof Employee e) {
                int unread = ctx.getInbox().unreadCount(e);
                l.setText(e + (unread > 0 && index >= 0 ? "   \u00B7 " + unread + " new" : ""));
            }
            return l;
        }
    }

    /** Renders a notification as a colored card. */
    @SuppressWarnings("serial")   // Swing components are never serialized in this application
    private static class NoticeRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focus) {
            Notice n = (Notice) value;
            String hex = String.format("#%06X", n.color().getRGB() & 0xFFFFFF);
            JLabel l = (JLabel) super.getListCellRendererComponent(list, "", index, selected, focus);
            l.setText("<html><body style='width:215px'><b><font color='" + hex + "'>" + escape(n.title()) + "</font></b>"
                    + "<br><font color='#55606E'>" + escape(n.detail()) + "</font>"
                    + "<br><font color='#9AA3AF' size=-2>" + n.time() + "</font></html>");
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 4, 1, 0, n.color()),
                    BorderFactory.createEmptyBorder(5, 8, 5, 6)));
            return l;
        }

        private static String escape(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
