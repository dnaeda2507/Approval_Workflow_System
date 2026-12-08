package com.cse351.workflow.gui;

import com.cse351.workflow.factory.RequestForm;
import com.cse351.workflow.model.LeaveType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Calendar;
import java.util.Date;
import java.util.function.Consumer;

/**
 * Left panel: forms for new leave and expense requests. It only fills a RequestForm;
 * the request object itself is created by the factory of its family (Abstract Factory).
 */
@SuppressWarnings("serial")   // Swing components are never serialized in this application
class NewRequestPanel extends JPanel {

    private final Consumer<RequestForm> onSubmit;

    // leave form (default: next Monday and Tuesday, i.e. 2 working days)
    private final JComboBox<LeaveType> leaveType = new JComboBox<>(LeaveType.values());
    private final JSpinner leaveStart = dateSpinner(0);
    private final JSpinner leaveEnd = dateSpinner(1);
    private final JTextField leaveReason = new JTextField("Family visit");

    // expense form
    private final JSpinner expenseAmount = new JSpinner(new SpinnerNumberModel(5000.0, 0.0, 10_000_000.0, 250.0));
    private final JComboBox<String> expenseCategory =
            new JComboBox<>(new String[]{"TRAVEL", "EQUIPMENT", "TRAINING", "GENERAL"});
    private final JCheckBox expenseReceipt = new JCheckBox("Receipt attached", true);

    // travel form (default: Wednesday to Friday of next week)
    private final JTextField travelDestination = new JTextField("Ankara");
    private final JSpinner travelStart = dateSpinner(2);
    private final JSpinner travelEnd = dateSpinner(4);
    private final JSpinner travelCost = new JSpinner(new SpinnerNumberModel(4000.0, 0.0, 10_000_000.0, 500.0));
    private final JTextField travelPurpose = new JTextField("Customer meeting");

    NewRequestPanel(Consumer<RequestForm> onSubmit) {
        super(new BorderLayout(0, 10));
        this.onSubmit = onSubmit;
        Theme.titled(this, "New Request", "Factory + Template");

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Leave", buildLeaveForm());
        tabs.addTab("Expense", buildExpenseForm());
        tabs.addTab("Travel", buildTravelForm());
        add(tabs, BorderLayout.NORTH);
        add(buildLimitsInfo(), BorderLayout.CENTER);
    }

    // ---------------- forms ----------------

    private JPanel buildLeaveForm() {
        JPanel p = formPanel();
        int row = 0;
        addRow(p, row++, "Leave type", leaveType);
        addRow(p, row++, "Start date", leaveStart);
        addRow(p, row++, "End date", leaveEnd);
        addRow(p, row++, "Reason", leaveReason);

        JButton submit = new JButton("Submit leave request");
        submit.addActionListener(e -> onSubmit.accept(RequestForm.leave(
                (LeaveType) leaveType.getSelectedItem(), toLocalDate(leaveStart), toLocalDate(leaveEnd),
                leaveReason.getText().trim())));
        addButton(p, row, submit);
        return p;
    }

    private JPanel buildExpenseForm() {
        JPanel p = formPanel();
        expenseCategory.setEditable(true);
        int row = 0;
        addRow(p, row++, "Amount (TL)", expenseAmount);
        addRow(p, row++, "Category", expenseCategory);
        addRow(p, row++, "", expenseReceipt);

        JButton submit = new JButton("Submit expense request");
        submit.addActionListener(e -> onSubmit.accept(RequestForm.expense(
                ((Number) expenseAmount.getValue()).doubleValue(),
                String.valueOf(expenseCategory.getSelectedItem()),
                expenseReceipt.isSelected())));
        addButton(p, row, submit);
        return p;
    }

    private JPanel buildTravelForm() {
        JPanel p = formPanel();
        int row = 0;
        addRow(p, row++, "Destination", travelDestination);
        addRow(p, row++, "Start date", travelStart);
        addRow(p, row++, "End date", travelEnd);
        addRow(p, row++, "Cost (TL)", travelCost);
        addRow(p, row++, "Purpose", travelPurpose);

        JButton submit = new JButton("Submit travel request");
        submit.addActionListener(e -> onSubmit.accept(RequestForm.travel(
                travelDestination.getText(), toLocalDate(travelStart), toLocalDate(travelEnd),
                ((Number) travelCost.getValue()).doubleValue(), travelPurpose.getText().trim())));
        addButton(p, row, submit);
        return p;
    }

    private JLabel buildLimitsInfo() {
        JLabel info = new JLabel("<html>"
                + "<b>Approval chains</b> (Chain of Responsibility)<br><br>"
                + "<table cellpadding=1>"
                + "<tr><td></td><td><u>Leave</u></td><td><u>Expense</u></td><td><u>Travel</u></td></tr>"
                + "<tr><td>Dept. Mgr</td><td>2 days</td><td>1,000</td><td>5,000</td></tr>"
                + "<tr><td>HR Mgr</td><td>7 days</td><td>-</td><td>-</td></tr>"
                + "<tr><td>Finance Mgr</td><td>-</td><td>10,000</td><td>20,000</td></tr>"
                + "<tr><td>General Mgr</td><td>any</td><td>any</td><td>any</td></tr>"
                + "</table><br>"
                + "<font color='#7A8394'>Each level approves within its limit,<br>"
                + "otherwise the request moves up.<br>"
                + "Sick leave ends at HR (no limit) and,<br>like unpaid leave, uses no balance.<br>"
                + "Leave days are working days (Mon-Fri).<br>"
                + "Your own level is skipped.</font>"
                + "</html>");
        info.setVerticalAlignment(JLabel.TOP);
        info.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 0));
        return info;
    }

    // ---------------- helpers ----------------

    private static JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return p;
    }

    private static void addRow(JPanel p, int row, String label, Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 0, 4, 8);
        c.anchor = GridBagConstraints.WEST;
        p.add(new JLabel(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);
        p.add(field, c);
    }

    private static void addButton(JPanel p, int row, JButton button) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(12, 0, 0, 0);
        p.add(button, c);
    }

    /** A date spinner starting at next Monday plus the given number of days. */
    private static JSpinner dateSpinner(int daysAfterNextMonday) {
        LocalDate day = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(daysAfterNextMonday);
        Date start = Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner s = new JSpinner(new SpinnerDateModel(start, null, null, Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "yyyy-MM-dd"));
        return s;
    }

    private static LocalDate toLocalDate(JSpinner spinner) {
        Date d = (Date) spinner.getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
