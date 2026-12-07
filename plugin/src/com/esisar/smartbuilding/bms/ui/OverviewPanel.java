package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceCategory;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.bms.DeviceStatus;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;

/**
 * Tab 1: Overview — Building Status (Energy, Device Stats, Environment, System Status).
 */
public class OverviewPanel extends JPanel {
    private final BmsDataService bms;

    private final JLabel lblSystemStatus = new JLabel("NORMAL", SwingConstants.CENTER);
    private final JLabel lblTotalPower = new JLabel("0 W");
    private final JLabel lblTotalEnergy = new JLabel("0.000 kWh");
    private final JLabel lblAcPower = new JLabel("0 W (0%)");
    private final JLabel lblDcPower = new JLabel("0 W (0%)");

    private final JLabel lblDevTotal = new JLabel("0");
    private final JLabel lblDevSensors = new JLabel("0");
    private final JLabel lblDevActuators = new JLabel("0");
    private final JLabel lblDevOnline = new JLabel("0");
    private final JLabel lblDevOffline = new JLabel("0");
    private final JLabel lblDevWarn = new JLabel("0");

    private final JLabel lblAvgTemp = new JLabel("-- °C");
    private final JLabel lblAvgRh = new JLabel("-- %");
    private final JLabel lblAvgLux = new JLabel("-- lx");
    private final JLabel lblOccupancy = new JLabel("Unoccupied");

    public OverviewPanel(BmsDataService bms) {
        this.bms = bms;
        setLayout(new BorderLayout(12, 12));
        setBackground(BmsTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Top System Status Banner
        JPanel statusBanner = new JPanel(new BorderLayout());
        statusBanner.setBackground(BmsTheme.BG_CARD);
        statusBanner.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BmsTheme.BORDER_CARD),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        JLabel hdr = new JLabel("Building Management System — Live Overview (Simulated)");
        hdr.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        hdr.setForeground(BmsTheme.TEXT_PRIMARY);
        lblSystemStatus.setOpaque(true);
        lblSystemStatus.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        lblSystemStatus.setForeground(Color.WHITE);
        lblSystemStatus.setBorder(BorderFactory.createEmptyBorder(6, 18, 6, 18));
        statusBanner.add(hdr, BorderLayout.WEST);
        statusBanner.add(lblSystemStatus, BorderLayout.EAST);
        add(statusBanner, BorderLayout.NORTH);

        // Main 3-section grid
        JPanel sections = new JPanel(new GridLayout(3, 1, 10, 12));
        sections.setBackground(BmsTheme.BG_APP);

        // A. Building Energy Consumption
        JPanel energySec = new JPanel(new GridLayout(1, 4, 10, 10));
        energySec.setBackground(BmsTheme.BG_APP);
        energySec.setBorder(BorderFactory.createTitledBorder("A. Building Energy Consumption"));
        energySec.add(BmsTheme.createKpiCard("Total Instantaneous Power", lblTotalPower, BmsTheme.TEXT_PRIMARY));
        energySec.add(BmsTheme.createKpiCard("Total Energy Consumption", lblTotalEnergy, BmsTheme.TEXT_PRIMARY));
        energySec.add(BmsTheme.createKpiCard("AC Power & Share", lblAcPower, BmsTheme.AC_ORANGE));
        energySec.add(BmsTheme.createKpiCard("DC Power & Share", lblDcPower, BmsTheme.DC_BLUE));

        // B. Device Statistics
        JPanel devSec = new JPanel(new GridLayout(1, 6, 10, 10));
        devSec.setBackground(BmsTheme.BG_APP);
        devSec.setBorder(BorderFactory.createTitledBorder("B. Device Statistics"));
        devSec.add(BmsTheme.createKpiCard("Total Devices", lblDevTotal, BmsTheme.TEXT_PRIMARY));
        devSec.add(BmsTheme.createKpiCard("Sensors", lblDevSensors, BmsTheme.INFO_BLUE));
        devSec.add(BmsTheme.createKpiCard("Actuators / Loads", lblDevActuators, BmsTheme.DC_BLUE));
        devSec.add(BmsTheme.createKpiCard("Online", lblDevOnline, BmsTheme.STATUS_GREEN));
        devSec.add(BmsTheme.createKpiCard("Offline", lblDevOffline, BmsTheme.STATUS_OFFLINE));
        devSec.add(BmsTheme.createKpiCard("Warnings", lblDevWarn, BmsTheme.STATUS_WARNING));

        // C. Environmental Conditions
        JPanel envSec = new JPanel(new GridLayout(1, 4, 10, 10));
        envSec.setBackground(BmsTheme.BG_APP);
        envSec.setBorder(BorderFactory.createTitledBorder("C. Environmental Conditions (Simulated)"));
        envSec.add(BmsTheme.createKpiCard("Average Temperature", lblAvgTemp, BmsTheme.STATUS_CRITICAL));
        envSec.add(BmsTheme.createKpiCard("Average Humidity", lblAvgRh, BmsTheme.DC_BLUE));
        envSec.add(BmsTheme.createKpiCard("Ambient Light Level", lblAvgLux, BmsTheme.STATUS_WARNING));
        envSec.add(BmsTheme.createKpiCard("Building Occupancy", lblOccupancy, BmsTheme.STATUS_GREEN));

        sections.add(energySec);
        sections.add(devSec);
        sections.add(envSec);
        add(sections, BorderLayout.CENTER);
    }

    public void refresh() {
        lblTotalPower.setText(String.format(Locale.US, "%.1f W", bms.getTotalPowerW()));
        lblTotalEnergy.setText(String.format(Locale.US, "%.4f kWh", bms.getTotalEnergyKwh()));
        lblAcPower.setText(String.format(Locale.US, "%.1f W (%.1f%%)", bms.getTotalAcPowerW(), bms.getAcPowerPct()));
        lblDcPower.setText(String.format(Locale.US, "%.1f W (%.1f%%)", bms.getTotalDcPowerW(), bms.getDcPowerPct()));

        List<DeviceMetadata> devs = bms.getDevices();
        int sensors = 0, actuators = 0, online = 0, offline = 0, warn = 0;
        for (DeviceMetadata d : devs) {
            if (d.deviceCategory == DeviceCategory.SENSOR) sensors++;
            else actuators++;
            if (d.currentStatus == DeviceStatus.ONLINE) online++;
            else if (d.currentStatus == DeviceStatus.OFFLINE) offline++;
            else if (d.currentStatus == DeviceStatus.WARNING) warn++;
        }
        lblDevTotal.setText(String.valueOf(devs.size()));
        lblDevSensors.setText(String.valueOf(sensors));
        lblDevActuators.setText(String.valueOf(actuators));
        lblDevOnline.setText(String.valueOf(online));
        lblDevOffline.setText(String.valueOf(offline));
        lblDevWarn.setText(String.valueOf(warn));

        lblAvgTemp.setText(String.format(Locale.US, "%.1f °C", bms.getAvgTempC()));
        lblAvgRh.setText(String.format(Locale.US, "%.1f %%", bms.getAvgHumidityPct()));
        lblAvgLux.setText(String.format(Locale.US, "%.0f lx", bms.getAvgLux()));
        lblOccupancy.setText(bms.isAnyRoomOccupied() ? "Occupied" : "Unoccupied");

        BmsDataService.SystemStatus st = bms.getSystemStatus();
        lblSystemStatus.setText("SYSTEM: " + st.getLabel().toUpperCase());
        if (st == BmsDataService.SystemStatus.CRITICAL) {
            lblSystemStatus.setBackground(BmsTheme.STATUS_CRITICAL);
        } else if (st == BmsDataService.SystemStatus.WARNING) {
            lblSystemStatus.setBackground(BmsTheme.STATUS_WARNING);
        } else {
            lblSystemStatus.setBackground(BmsTheme.STATUS_GREEN);
        }
    }
}
