package com.cse351.workflow.gui;

import com.cse351.workflow.model.ApprovalRecord;
import com.cse351.workflow.model.ApprovalRequest;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Shows the selected request: its approval path through the chain, its history and the
 * Approve / Reject / Cancel buttons. The buttons are not hidden for the "wrong" user on
 * purpose: the State and Chain classes decide, and their error message is shown.
 */
@SuppressWarnings("serial")   // Swing components are never serialized in this application
class RequestDetailPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JLabel title = new JLabel("Select a request to see its details");
    private final JLabel statusBadge = new JLabel();
    private final JPanel chainStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
    private final DefaultTableModel historyModel =
            new DefaultTableModel(new String[]{"Time", "User", "Action", "Comment"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) { return false; }
            };
    private final JButton approveButton = new JButton("Approve");
    private final JButton rejectButton = new JButton("Reject...");
    private final JButton cancelButton = new JButton("Cancel request");

    private ApprovalRequest current;

    RequestDetailPanel(Consumer<ApprovalRequest> onApprove,
                       Consumer<ApprovalRequest> onReject,
                       Consumer<ApprovalRequest> onCancel) {
        super(new BorderLayout(0, 6));
        Theme.titled(this, "Request Details", "State + Chain of Responsibility");

        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        statusBadge.setOpaque(true);
        statusBadge.setFont(statusBadge.getFont().deriveFont(Font.BOLD, 12f));
        statusBadge.setVisible(false);

        // badge first, title in the center: a long title is shortened with "..." instead of wrapping
        JPanel left = new JPanel(new BorderLayout(8, 0));
        left.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        left.add(statusBadge, BorderLayout.WEST);
        left.add(title, BorderLayout.CENTER);

        approveButton.addActionListener(e -> { if (current != null) onApprove.accept(current); });
        rejectButton.addActionListener(e -> { if (current != null) onReject.accept(current); });
        cancelButton.addActionListener(e -> { if (current != null) onCancel.accept(current); });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(approveButton);
        buttons.add(rejectButton);
        buttons.add(cancelButton);
        setButtonsEnabled(false);

        JPanel header = new JPanel(new BorderLayout());
        header.add(left, BorderLayout.CENTER);
        header.add(buttons, BorderLayout.EAST);

        JPanel chainBox = new JPanel();
        chainBox.setLayout(new BoxLayout(chainBox, BoxLayout.Y_AXIS));
        JLabel chainLabel = new JLabel("Approval path");
        chainLabel.setForeground(Theme.HINT);
        chainLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 0, 0));
        chainLabel.setAlignmentX(LEFT_ALIGNMENT);
        chainStrip.setAlignmentX(LEFT_ALIGNMENT);
        chainBox.add(chainLabel);
        chainBox.add(chainStrip);

        JPanel top = new JPanel(new BorderLayout());
        top.add(header, BorderLayout.NORTH);
        top.add(chainBox, BorderLayout.CENTER);

        JTable history = new JTable(historyModel);
        history.setRowHeight(22);
        history.getColumnModel().getColumn(0).setMaxWidth(80);
        history.getColumnModel().getColumn(1).setMinWidth(215);
        history.getColumnModel().getColumn(1).setMaxWidth(240);
        history.getColumnModel().getColumn(2).setMinWidth(95);
        history.getColumnModel().getColumn(2).setMaxWidth(110);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(history), BorderLayout.CENTER);
    }

    void showRequest(ApprovalRequest r) {
        current = r;
        chainStrip.removeAll();
        historyModel.setRowCount(0);
        if (r == null) {
            title.setText("Select a request to see its details");
            statusBadge.setVisible(false);
            setButtonsEnabled(false);
            revalidate();
            repaint();
            return;
        }

        String status = r.getStateName();
        title.setText(r.getId() + "  \u2013  " + r.getRequester().getName() + ", " + r.getSummary());
        statusBadge.setText(" " + status + " ");
        statusBadge.setForeground(Theme.statusFg(status));
        statusBadge.setBackground(Theme.statusBg(status));
        statusBadge.setBorder(BorderFactory.createLineBorder(Theme.statusFg(status)));
        statusBadge.setVisible(true);
        setButtonsEnabled(true);

        for (ApprovalRecord rec : r.getHistory()) {
            if (chainStrip.getComponentCount() > 0) {
                chainStrip.add(arrow());
            }
            String who = rec.getApprover().getName();
            switch (rec.getDecision()) {
                case "SUBMITTED" -> chainStrip.add(chip(who, "submitted", Theme.BLUE, Theme.BLUE_BG, false));
                case "FORWARDED" -> chainStrip.add(chip(who, "approved & forwarded", Theme.GREEN, Color.WHITE, false));
                case "APPROVED" -> chainStrip.add(chip(who, "FINAL APPROVAL", Theme.GREEN, Theme.GREEN_BG, false));
                case "REJECTED" -> chainStrip.add(chip(who, "REJECTED", Theme.RED, Theme.RED_BG, false));
                default -> chainStrip.add(chip(who, rec.getDecision().toLowerCase(Locale.ROOT), Theme.GRAY, Theme.GRAY_BG, false));
            }
            historyModel.addRow(new Object[]{rec.getTimestamp().format(TIME),
                    rec.getApprover().toString(), rec.getDecision(), rec.getComment()});
        }
        if (r.getCurrentApprover() != null) {
            chainStrip.add(arrow());
            chainStrip.add(chip(r.getCurrentApprover().getRole().toString(), "waiting...", Theme.AMBER, Theme.AMBER_BG, true));
        }
        revalidate();
        repaint();
    }

    ApprovalRequest getCurrent() { return current; }

    private void setButtonsEnabled(boolean enabled) {
        approveButton.setEnabled(enabled);
        rejectButton.setEnabled(enabled);
        cancelButton.setEnabled(enabled);
    }

    private static JLabel arrow() {
        JLabel arrow = new JLabel("\u2192");
        arrow.setForeground(Theme.HINT);
        arrow.setFont(arrow.getFont().deriveFont(16f));
        return arrow;
    }

    private static JLabel chip(String who, String what, Color fg, Color bg, boolean dashed) {
        JLabel l = new JLabel("<html><center><b>" + who + "</b><br><font size=-2>" + what + "</font></center></html>");
        l.setOpaque(true);
        l.setForeground(fg);
        l.setBackground(bg);
        l.setBorder(BorderFactory.createCompoundBorder(
                dashed ? BorderFactory.createDashedBorder(fg, 3, 3) : BorderFactory.createLineBorder(fg, 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        return l;
    }
}
