package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.bms.PowerType;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Locale;

/**
 * Tab 2: Energy Monitoring — AC/DC distribution cards, 4 charts, and device energy table.
 */
public class EnergyMonitoringPanel extends JPanel {
    private final BmsDataService bms;

    private final JLabel lblAcPower = new JLabel("0 W");
    private final JLabel lblAcEnergy = new JLabel("0.000 kWh");
    private final JLabel lblAcCount = new JLabel("0");
    private final JLabel lblDcPower = new JLabel("0 W");
    private final JLabel lblDcEnergy = new JLabel("0.000 kWh");
    private final JLabel lblDcCount = new JLabel("0");
    private final JLabel lblConvLoss = new JLabel("0.000 kWh");

    private final EnergyCharts.DonutChartPanel donutChart;
    private final EnergyCharts.DeviceBarChartPanel barChart;
    private final EnergyCharts.PowerLineChartPanel lineChart;
    private final EnergyCharts.AcDcComparisonBarPanel compChart;
    private final DefaultTableModel tableModel;

    public EnergyMonitoringPanel(BmsDataService bms) {
        this.bms = bms;
        setLayout(new BorderLayout(10, 10));
        setBackground(BmsTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top KPI cards (AC vs DC + Separate Conversion Loss)
        JPanel kpiRow = new JPanel(new GridLayout(1, 7, 8, 8));
        kpiRow.setBackground(BmsTheme.BG_APP);
        kpiRow.add(BmsTheme.createKpiCard("AC Power", lblAcPower, BmsTheme.AC_ORANGE));
        kpiRow.add(BmsTheme.createKpiCard("AC Energy", lblAcEnergy, BmsTheme.AC_ORANGE));
        kpiRow.add(BmsTheme.createKpiCard("AC Devices", lblAcCount, BmsTheme.AC_ORANGE));
        kpiRow.add(BmsTheme.createKpiCard("DC Power", lblDcPower, BmsTheme.DC_BLUE));
        kpiRow.add(BmsTheme.createKpiCard("DC Energy", lblDcEnergy, BmsTheme.DC_BLUE));
        kpiRow.add(BmsTheme.createKpiCard("DC Devices", lblDcCount, BmsTheme.DC_BLUE));
        kpiRow.add(BmsTheme.createKpiCard("Est. Conv. Loss", lblConvLoss, BmsTheme.STATUS_WARNING));
        add(kpiRow, BorderLayout.NORTH);

        // Center: 4 charts (2x2)
        JPanel chartsGrid = new JPanel(new GridLayout(2, 2, 8, 8));
        chartsGrid.setBackground(BmsTheme.BG_APP);
        donutChart = new EnergyCharts.DonutChartPanel(bms);
        barChart = new EnergyCharts.DeviceBarChartPanel(bms);
        lineChart = new EnergyCharts.PowerLineChartPanel(bms);
        compChart = new EnergyCharts.AcDcComparisonBarPanel(bms);
        chartsGrid.add(donutChart);
        chartsGrid.add(barChart);
        chartsGrid.add(lineChart);
        chartsGrid.add(compChart);
        add(chartsGrid, BorderLayout.CENTER);

        // Bottom: Device-level energy table
        String[] cols = {"Device", "Location", "Supply", "Rated Power", "Current Power", "Energy (kWh)", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(tableModel);
        tbl.setAutoCreateRowSorter(true);
        JScrollPane sp = new JScrollPane(tbl);
        sp.setPreferredSize(new java.awt.Dimension(800, 155));
        sp.setBorder(BorderFactory.createTitledBorder("Device-Level Energy Consumption"));
        add(sp, BorderLayout.SOUTH);
    }

    public void refresh() {
        int acCnt = 0, dcCnt = 0;
        tableModel.setRowCount(0);
        for (DeviceMetadata d : bms.getDevices()) {
            if (d.powerType == PowerType.AC) acCnt++;
            else if (d.powerType == PowerType.DC) dcCnt++;
            else { acCnt++; dcCnt++; }

            tableModel.addRow(new Object[]{
                d.deviceName,
                d.roomLocation,
                d.powerType.getLabel(),
                d.getRatedPowerDisplay(),
                d.isPowerConfigured() ? String.format(Locale.US, "%.1f W", d.currentPowerW) : "Not configured",
                d.isPowerConfigured() ? String.format(Locale.US, "%.5f", d.energyConsumptionKwh) : "Not configured",
                d.currentStatus.getLabel()
            });
        }

        lblAcPower.setText(String.format(Locale.US, "%.1f W (%.0f%%)", bms.getTotalAcPowerW(), bms.getAcPowerPct()));
        lblAcEnergy.setText(String.format(Locale.US, "%.4f kWh", bms.getTotalAcEnergyKwh()));
        lblAcCount.setText(String.valueOf(acCnt));

        lblDcPower.setText(String.format(Locale.US, "%.1f W (%.0f%%)", bms.getTotalDcPowerW(), bms.getDcPowerPct()));
        lblDcEnergy.setText(String.format(Locale.US, "%.4f kWh", bms.getTotalDcEnergyKwh()));
        lblDcCount.setText(String.valueOf(dcCnt));
        lblConvLoss.setText(String.format(Locale.US, "%.4f kWh", bms.getConversionLossKwh()));

        donutChart.repaint();
        barChart.repaint();
        lineChart.repaint();
        compChart.repaint();
    }
}
