package com.cse351.workflow.gui;

import com.cse351.workflow.model.ApprovalRequest;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Table model for one list of requests (my requests, waiting for me, all). */
@SuppressWarnings("serial")   // Swing components are never serialized in this application
class RequestTableModel extends AbstractTableModel {

    static final int STATUS_COLUMN = 4;
    private static final String[] COLUMNS = {"ID", "Type", "Requester", "Details", "Status", "Waiting for", "Created"};
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Supplier<List<ApprovalRequest>> source;
    private List<ApprovalRequest> rows = new ArrayList<>();

    /** @param source gives the rows to show, e.g. () -> service.listPendingFor(currentUser) */
    RequestTableModel(Supplier<List<ApprovalRequest>> source) {
        this.source = source;
    }

    void refresh() {
        rows = source.get();
        fireTableDataChanged();
    }

    ApprovalRequest getRequestAt(int row) { return rows.get(row); }

    int indexOf(String id) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getRowCount() { return rows.size(); }

    @Override
    public int getColumnCount() { return COLUMNS.length; }

    @Override
    public String getColumnName(int column) { return COLUMNS[column]; }

    @Override
    public Object getValueAt(int row, int column) {
        ApprovalRequest r = rows.get(row);
        return switch (column) {
            case 0 -> r.getId();
            case 1 -> r.getType();
            case 2 -> r.getRequester().getName();
            case 3 -> r.getSummary();
            case 4 -> r.getStateName();
            case 5 -> r.getCurrentApprover() == null ? "" : r.getCurrentApprover().getRole();
            case 6 -> r.getCreatedAt().format(TIME);
            default -> "";
        };
    }
}
