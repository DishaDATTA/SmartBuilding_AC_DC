package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceCategory;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.sim.SensorType;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Locale;

/**
 * Tab 3: Environmental Monitoring — Temperature, Humidity, Light, Occupancy + History Charts.
 */
public class EnvironmentalMonitoringPanel extends JPanel {
    private final BmsDataService bms;

    private final JLabel lblTempStats = new JLabel("-- °C");
    private final JLabel lblRhStats = new JLabel("-- %");
    private final JLabel lblLuxStats = new JLabel("-- lx");
    private final JLabel lblOccStats = new JLabel("Unoccupied");
    private final DefaultTableModel sensorTableModel;
    private final EnvHistoryChart tempChart;
    private final EnvHistoryChart rhChart;
    private final EnvHistoryChart luxChart;

    public EnvironmentalMonitoringPanel(BmsDataService bms) {
        this.bms = bms;
        setLayout(new BorderLayout(10, 10));
        setBackground(BmsTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel cards = new JPanel(new GridLayout(1, 4, 8, 8));
        cards.setBackground(BmsTheme.BG_APP);
        cards.add(BmsTheme.createKpiCard("Temperature (Cur / Min / Max)", lblTempStats, BmsTheme.STATUS_CRITICAL));
        cards.add(BmsTheme.createKpiCard("Humidity (Cur / Min / Max)", lblRhStats, BmsTheme.DC_BLUE));
        cards.add(BmsTheme.createKpiCard("Illuminance (Avg)", lblLuxStats, BmsTheme.STATUS_WARNING));
        cards.add(BmsTheme.createKpiCard("Occupancy Status", lblOccStats, BmsTheme.STATUS_GREEN));
        add(cards, BorderLayout.NORTH);

        JPanel charts = new JPanel(new GridLayout(1, 3, 8, 8));
        charts.setBackground(BmsTheme.BG_APP);
        tempChart = new EnvHistoryChart("Temperature History (°C)", BmsTheme.STATUS_CRITICAL, 0, 40.0);
        rhChart = new EnvHistoryChart("Humidity History (% RH)", BmsTheme.DC_BLUE, 1, 100.0);
        luxChart = new EnvHistoryChart("Light Level History (lux)", BmsTheme.STATUS_WARNING, 2, 2000.0);
        charts.add(tempChart);
        charts.add(rhChart);
        charts.add(luxChart);
        add(charts, BorderLayout.CENTER);

        String[] cols = {"Sensor ID", "Name", "Room", "Type", "Reading", "Min / Max Obs.", "Thresholds", "Source"};
        sensorTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(sensorTableModel);
        JScrollPane sp = new JScrollPane(tbl);
        sp.setPreferredSize(new java.awt.Dimension(800, 175));
        sp.setBorder(BorderFactory.createTitledBorder("Individual Environmental Sensors"));
        add(sp, BorderLayout.SOUTH);
    }

    public void refresh() {
        double tMin = Double.POSITIVE_INFINITY, tMax = Double.NEGATIVE_INFINITY;
        double hMin = Double.POSITIVE_INFINITY, hMax = Double.NEGATIVE_INFINITY;
        sensorTableModel.setRowCount(0);

        for (DeviceMetadata d : bms.getDevices()) {
            if (d.deviceCategory != DeviceCategory.SENSOR || d.sensorType == null) continue;
            if (d.sensorType == SensorType.TEMPERATURE && d.readingAvailable) {
                if (d.minObserved < tMin) tMin = d.minObserved;
                if (d.maxObserved > tMax) tMax = d.maxObserved;
            }
            if (d.sensorType == SensorType.HUMIDITY && d.readingAvailable) {
                if (d.minObserved < hMin) hMin = d.minObserved;
                if (d.maxObserved > hMax) hMax = d.maxObserved;
            }

            String readingStr = !d.readingAvailable ? "Unavailable"
                : (d.sensorType == SensorType.OCCUPANCY
                    ? (d.currentReading >= 0.5 ? "Occupied" : "Unoccupied")
                    : String.format(Locale.US, "%.2f %s", d.currentReading, d.measurementUnit));
            String minMaxStr = (d.minObserved < Double.POSITIVE_INFINITY)
                ? String.format(Locale.US, "%.1f / %.1f", d.minObserved, d.maxObserved)
                : "--";
            String threshStr = String.format(Locale.US, "%.1f .. %.1f", d.minThreshold, d.maxThreshold);
            String srcStr = d.readingAvailable ? "Simulated" : "Unavailable (Offline)";

            sensorTableModel.addRow(new Object[]{
                d.deviceId, d.deviceName, d.roomLocation, d.sensorType.getLabel(),
                readingStr, minMaxStr, threshStr, srcStr
            });
        }

        lblTempStats.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        lblRhStats.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        lblTempStats.setText(tMin < Double.POSITIVE_INFINITY
            ? String.format(Locale.US, "%.1f° (%.1f / %.1f)", bms.getAvgTempC(), tMin, tMax)
            : String.format(Locale.US, "%.1f °C", bms.getAvgTempC()));
        lblRhStats.setText(hMin < Double.POSITIVE_INFINITY
            ? String.format(Locale.US, "%.1f%% (%.1f / %.1f)", bms.getAvgHumidityPct(), hMin, hMax)
            : String.format(Locale.US, "%.1f %%", bms.getAvgHumidityPct()));
        lblLuxStats.setText(String.format(Locale.US, "%.0f lx", bms.getAvgLux()));
        lblOccStats.setText(bms.isAnyRoomOccupied() ? "Occupied" : "Unoccupied");

        tempChart.repaint();
        rhChart.repaint();
        luxChart.repaint();
    }

    private class EnvHistoryChart extends JPanel {
        private final Color color;
        private final int field;
        private final double defaultMax;

        EnvHistoryChart(String title, Color color, int field, double defaultMax) {
            this.color = color;
            this.field = field;
            this.defaultMax = defaultMax;
            setBackground(BmsTheme.BG_CARD);
            setBorder(BorderFactory.createTitledBorder(title));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            List<BmsDataService.HistoryPoint> pts = bms.getHistory();
            int padL = 38, padR = 12, padT = 24, padB = 20;
            int pw = Math.max(20, getWidth() - padL - padR);
            int ph = Math.max(20, getHeight() - padT - padB);
            g2.setColor(BmsTheme.BORDER_CARD);
            g2.drawRect(padL, padT, pw, ph);

            if (pts.size() < 2) {
                g2.setColor(BmsTheme.TEXT_MUTED);
                g2.drawString("Waiting for simulation...", padL + 10, padT + ph / 2);
                return;
            }

            double maxVal = defaultMax;
            for (BmsDataService.HistoryPoint p : pts) {
                double v = getVal(p);
                if (v > maxVal) maxVal = v;
            }
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.0f));
            int n = pts.size();
            for (int i = 1; i < n; i++) {
                int x0 = padL + ((i - 1) * pw) / (n - 1);
                int x1 = padL + (i * pw) / (n - 1);
                int y0 = padT + ph - (int) Math.round(Math.min(1.0, Math.max(0.0, getVal(pts.get(i - 1)) / maxVal)) * ph);
                int y1 = padT + ph - (int) Math.round(Math.min(1.0, Math.max(0.0, getVal(pts.get(i)) / maxVal)) * ph);
                g2.drawLine(x0, y0, x1, y1);
            }
            g2.setColor(BmsTheme.TEXT_MUTED);
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            g2.drawString(String.format("%.0f", maxVal), 4, padT + 10);
        }

        private double getVal(BmsDataService.HistoryPoint p) {
            if (field == 0) return p.avgTempC;
            if (field == 1) return p.avgRhPct;
            return p.avgLux;
        }
    }
}
