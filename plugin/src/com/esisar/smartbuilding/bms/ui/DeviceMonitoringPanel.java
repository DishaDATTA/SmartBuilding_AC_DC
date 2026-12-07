package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceCategory;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.bms.DeviceStatus;
import com.esisar.smartbuilding.bms.PowerType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tab 4: Device Monitoring — Filterable/searchable device table + detail & metadata editor.
 */
public class DeviceMonitoringPanel extends JPanel {
    private final BmsDataService bms;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField txtSearch = new JTextField(18);
    private final JComboBox<String> cmbFilter = new JComboBox<>(new String[]{
        "All Devices", "Sensors", "Actuators", "AC Devices", "DC Devices", "Online", "Offline", "Warnings"
    });

    private final List<DeviceMetadata> filteredDevices = new ArrayList<>();
    private DeviceMetadata selectedDevice;

    // Detail inspector fields
    private final JLabel lblDetailHeader = new JLabel("Select a device to inspect");
    private final JLabel lblDetailStats = new JLabel(" ");
    private final JComboBox<PowerType> cmbPowerType = new JComboBox<>(PowerType.values());
    private final JTextField txtVoltage = new JTextField(8);
    private final JTextField txtRatedPower = new JTextField(8);
    private final JTextField txtProtocol = new JTextField(14);
    private final JTextField txtMinThresh = new JTextField(8);
    private final JTextField txtMaxThresh = new JTextField(8);

    public DeviceMonitoringPanel(BmsDataService bms) {
        this.bms = bms;
        setLayout(new BorderLayout(10, 10));
        setBackground(BmsTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top filter/search bar
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        topBar.setBackground(BmsTheme.BG_CARD);
        topBar.setBorder(BorderFactory.createLineBorder(BmsTheme.BORDER_CARD));
        topBar.add(new JLabel("Filter:"));
        topBar.add(cmbFilter);
        topBar.add(new JLabel("Search:"));
        topBar.add(txtSearch);
        JButton btnApply = new JButton("Search / Filter");
        btnApply.addActionListener(e -> refresh());
        txtSearch.addActionListener(e -> refresh());
        cmbFilter.addActionListener(e -> refresh());
        topBar.add(btnApply);
        add(topBar, BorderLayout.NORTH);

        // Center table
        String[] cols = {"Device ID", "Device Name", "Category", "Power", "Voltage", "Rated Power", "Protocol", "Status", "Location"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedDetail();
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Right detail & metadata editor panel
        JPanel detailPanel = new JPanel(new BorderLayout(8, 8));
        detailPanel.setPreferredSize(new java.awt.Dimension(330, 400));
        detailPanel.setBackground(BmsTheme.BG_CARD);
        detailPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Device Details & Metadata"),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.setBackground(BmsTheme.BG_CARD);
        form.add(new JLabel("Power Type:")); form.add(cmbPowerType);
        form.add(new JLabel("Voltage (V):")); form.add(txtVoltage);
        form.add(new JLabel("Rated Power (W):")); form.add(txtRatedPower);
        form.add(new JLabel("Protocol:")); form.add(txtProtocol);
        form.add(new JLabel("Min Threshold:")); form.add(txtMinThresh);
        form.add(new JLabel("Max Threshold:")); form.add(txtMaxThresh);

        JButton btnSave = new JButton("Save Metadata");
        btnSave.addActionListener(e -> saveDetail());

        detailPanel.add(lblDetailHeader, BorderLayout.NORTH);
        detailPanel.add(form, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.setBackground(BmsTheme.BG_CARD);
        south.add(lblDetailStats, BorderLayout.CENTER);
        south.add(btnSave, BorderLayout.SOUTH);
        detailPanel.add(south, BorderLayout.SOUTH);

        add(detailPanel, BorderLayout.EAST);
    }

    public void refresh() {
        String filter = (String) cmbFilter.getSelectedItem();
        String q = txtSearch.getText() != null ? txtSearch.getText().trim().toLowerCase() : "";

        filteredDevices.clear();
        tableModel.setRowCount(0);

        for (DeviceMetadata d : bms.getDevices()) {
            if (!matchesFilter(d, filter)) continue;
            if (!q.isEmpty() && !(d.deviceId.toLowerCase().contains(q)
                    || d.deviceName.toLowerCase().contains(q)
                    || d.roomLocation.toLowerCase().contains(q)
                    || d.protocol.toLowerCase().contains(q))) {
                continue;
            }
            filteredDevices.add(d);
            tableModel.addRow(new Object[]{
                d.deviceId,
                d.deviceName,
                d.deviceCategory.getLabel(),
                d.powerType.getLabel(),
                String.format(Locale.US, "%.0f V", d.operatingVoltageV),
                d.getRatedPowerDisplay(),
                d.protocol,
                d.currentStatus.getLabel(),
                d.roomLocation
            });
        }
    }

    private boolean matchesFilter(DeviceMetadata d, String filter) {
        if (filter == null || filter.equals("All Devices")) return true;
        switch (filter) {
            case "Sensors": return d.deviceCategory == DeviceCategory.SENSOR;
            case "Actuators": return d.deviceCategory == DeviceCategory.ACTUATOR;
            case "AC Devices": return d.powerType == PowerType.AC;
            case "DC Devices": return d.powerType == PowerType.DC;
            case "Online": return d.currentStatus == DeviceStatus.ONLINE;
            case "Offline": return d.currentStatus == DeviceStatus.OFFLINE;
            case "Warnings": return d.currentStatus == DeviceStatus.WARNING;
            default: return true;
        }
    }

    private void loadSelectedDetail() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= filteredDevices.size()) return;
        selectedDevice = filteredDevices.get(modelRow);

        lblDetailHeader.setText("<html><b>" + selectedDevice.deviceName + "</b><br>"
            + selectedDevice.deviceId + " (" + selectedDevice.roomLocation + ")</html>");
        cmbPowerType.setSelectedItem(selectedDevice.powerType);
        txtVoltage.setText(String.format(Locale.US, "%.1f", selectedDevice.operatingVoltageV));
        txtRatedPower.setText(selectedDevice.isPowerConfigured() ? String.format(Locale.US, "%.1f", selectedDevice.ratedPowerW) : "");
        txtProtocol.setText(selectedDevice.protocol);
        txtMinThresh.setText(String.format(Locale.US, "%.1f", selectedDevice.minThreshold));
        txtMaxThresh.setText(String.format(Locale.US, "%.1f", selectedDevice.maxThreshold));

        String readingInfo = (selectedDevice.deviceCategory == DeviceCategory.SENSOR && selectedDevice.readingAvailable)
            ? String.format(Locale.US, "Reading: %.2f %s", selectedDevice.currentReading, selectedDevice.measurementUnit)
            : String.format(Locale.US, "State: %s (%d%%)", selectedDevice.operatingState ? "ON" : "OFF", selectedDevice.dimLevelPct);

        lblDetailStats.setText(String.format(Locale.US,
            "<html>%s<br>Current Power: <b>%.1f W</b> | Energy: <b>%.4f kWh</b></html>",
            readingInfo, selectedDevice.currentPowerW, selectedDevice.energyConsumptionKwh));
    }

    private void saveDetail() {
        if (selectedDevice == null) return;
        try {
            selectedDevice.powerType = (PowerType) cmbPowerType.getSelectedItem();
            selectedDevice.operatingVoltageV = Double.parseDouble(txtVoltage.getText().trim());
            String rp = txtRatedPower.getText().trim();
            selectedDevice.ratedPowerW = rp.isEmpty() ? null : Double.parseDouble(rp);
            selectedDevice.protocol = txtProtocol.getText().trim();
            selectedDevice.minThreshold = Double.parseDouble(txtMinThresh.getText().trim());
            selectedDevice.maxThreshold = Double.parseDouble(txtMaxThresh.getText().trim());
            bms.saveDeviceConfig(selectedDevice);
            refresh();
            loadSelectedDetail();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numeric values.", "Invalid Input", JOptionPane.WARNING_MESSAGE);
        }
    }
}
