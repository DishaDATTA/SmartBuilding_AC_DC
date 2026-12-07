package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.AlertRecord;
import com.esisar.smartbuilding.bms.BmsDataService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Tab 5: Alerts and Event Management — Color-coded severity, acknowledge, filter, and history.
 */
public class AlertsPanel extends JPanel {
    private final BmsDataService bms;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<String> cmbSeverity = new JComboBox<>(new String[]{"All", "Critical", "Warning", "Information"});
    private final JCheckBox chkShowHistory = new JCheckBox("Show Full Event History", false);
    private final List<AlertRecord> displayed = new ArrayList<>();

    public AlertsPanel(BmsDataService bms) {
        this.bms = bms;
        setLayout(new BorderLayout(10, 10));
        setBackground(BmsTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        topBar.setBackground(BmsTheme.BG_CARD);
        topBar.setBorder(BorderFactory.createLineBorder(BmsTheme.BORDER_CARD));
        topBar.add(new JLabel("Severity:"));
        topBar.add(cmbSeverity);
        topBar.add(chkShowHistory);

        JButton btnAck = new JButton("Acknowledge Selected");
        JButton btnClearRes = new JButton("Clear Resolved");
        btnAck.addActionListener(e -> acknowledgeSelected());
        btnClearRes.addActionListener(e -> {
            bms.getAlertManager().clearResolved();
            refresh();
        });
        cmbSeverity.addActionListener(e -> refresh());
        chkShowHistory.addActionListener(e -> refresh());

        topBar.add(btnAck);
        topBar.add(btnClearRes);
        add(topBar, BorderLayout.NORTH);

        String[] cols = {"ID", "Timestamp", "Severity", "Source", "Description", "Value", "Threshold", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        table.getColumnModel().getColumn(2).setCellRenderer(new SeverityRenderer());
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void refresh() {
        List<AlertRecord> src = chkShowHistory.isSelected()
            ? bms.getAlertManager().getEventHistory()
            : bms.getAlertManager().getActiveAlerts();
        String sevFilter = (String) cmbSeverity.getSelectedItem();

        displayed.clear();
        tableModel.setRowCount(0);
        for (AlertRecord r : src) {
            if (sevFilter != null && !sevFilter.equals("All") && !r.severity.getLabel().equals(sevFilter)) {
                continue;
            }
            displayed.add(r);
            String status = r.resolved ? "Resolved" : (r.acknowledged ? "Acknowledged" : "Active");
            tableModel.addRow(new Object[]{
                r.id, r.timestampStr, r.severity.getLabel(), r.sourceName,
                r.description, r.currentValue, r.thresholdValue, status
            });
        }
    }

    private void acknowledgeSelected() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < displayed.size()) {
            bms.getAlertManager().acknowledgeById(displayed.get(row).id);
            refresh();
        }
    }

    private static class SeverityRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int r, int c) {
            Component comp = super.getTableCellRendererComponent(tbl, val, sel, foc, r, c);
            if (!sel && val != null) {
                String s = val.toString();
                if (s.equals("Critical")) {
                    comp.setForeground(Color.WHITE);
                    comp.setBackground(BmsTheme.STATUS_CRITICAL);
                } else if (s.equals("Warning")) {
                    comp.setForeground(Color.WHITE);
                    comp.setBackground(BmsTheme.STATUS_WARNING);
                } else {
                    comp.setForeground(Color.WHITE);
                    comp.setBackground(BmsTheme.INFO_BLUE);
                }
            }
            return comp;
        }
    }
}
