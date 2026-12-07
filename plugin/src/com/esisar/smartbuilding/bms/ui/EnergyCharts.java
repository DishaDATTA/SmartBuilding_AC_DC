package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.bms.PowerType;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Locale;

/**
 * Custom Swing chart panels for AC/DC Energy Monitoring (Donut, Bar, Line, Comparison).
 */
public final class EnergyCharts {
    private EnergyCharts() { }

    public static class DonutChartPanel extends JPanel {
        private final BmsDataService bms;

        public DonutChartPanel(BmsDataService bms) {
            this.bms = bms;
            setBackground(BmsTheme.BG_CARD);
            setBorder(BorderFactory.createTitledBorder("AC vs. DC Energy Share (kWh)"));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            double ac = bms.getTotalAcEnergyKwh();
            double dc = bms.getTotalDcEnergyKwh();
            double tot = ac + dc;
            if (tot <= 0.0) {
                ac = bms.getTotalAcPowerW();
                dc = bms.getTotalDcPowerW();
                tot = ac + dc;
            }

            int size = Math.min(getWidth() - 40, getHeight() - 60);
            int x = (getWidth() - size) / 2;
            int y = 26;

            if (tot <= 0.0) {
                g2.setColor(BmsTheme.STATUS_OFFLINE);
                g2.drawOval(x, y, size, size);
                g2.drawString("No active load", x + size / 2 - 35, y + size / 2);
                return;
            }

            int acAngle = (int) Math.round((ac / tot) * 360.0);
            g2.setColor(BmsTheme.AC_ORANGE);
            g2.fillArc(x, y, size, size, 90, -acAngle);
            g2.setColor(BmsTheme.DC_BLUE);
            g2.fillArc(x, y, size, size, 90 - acAngle, -(360 - acAngle));

            // Donut hole
            int inner = (int) (size * 0.56);
            int ix = x + (size - inner) / 2;
            int iy = y + (size - inner) / 2;
            g2.setColor(BmsTheme.BG_CARD);
            g2.fillOval(ix, iy, inner, inner);

            g2.setColor(BmsTheme.TEXT_PRIMARY);
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            String center = String.format(Locale.US, "%.1f%% DC", (dc / tot) * 100.0);
            g2.drawString(center, ix + inner / 2 - 26, iy + inner / 2 + 4);

            // Legend
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            g2.setColor(BmsTheme.AC_ORANGE);
            g2.fillRect(14, getHeight() - 22, 10, 10);
            g2.setColor(BmsTheme.TEXT_PRIMARY);
            g2.drawString(String.format(Locale.US, "AC: %.1f%%", (ac / tot) * 100.0), 28, getHeight() - 13);

            g2.setColor(BmsTheme.DC_BLUE);
            g2.fillRect(getWidth() / 2, getHeight() - 22, 10, 10);
            g2.setColor(BmsTheme.TEXT_PRIMARY);
            g2.drawString(String.format(Locale.US, "DC: %.1f%%", (dc / tot) * 100.0), getWidth() / 2 + 14, getHeight() - 13);
        }
    }

    public static class DeviceBarChartPanel extends JPanel {
        private final BmsDataService bms;

        public DeviceBarChartPanel(BmsDataService bms) {
            this.bms = bms;
            setBackground(BmsTheme.BG_CARD);
            setBorder(BorderFactory.createTitledBorder("Power / Energy by Device"));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            List<DeviceMetadata> devs = bms.getDevices();
            double maxW = 10.0;
            int count = 0;
            for (DeviceMetadata d : devs) {
                if (d.isPowerConfigured()) {
                    count++;
                    if (d.currentPowerW > maxW) maxW = d.currentPowerW;
                }
            }
            if (count == 0) {
                g2.setColor(BmsTheme.TEXT_MUTED);
                g2.drawString("No powered devices configured.", 20, getHeight() / 2);
                return;
            }

            int padL = 38, padR = 14, padT = 26, padB = 34;
            int pw = Math.max(20, getWidth() - padL - padR);
            int ph = Math.max(20, getHeight() - padT - padB);
            int shown = Math.min(8, count);
            int barW = Math.max(12, (pw / shown) - 8);

            g2.setColor(BmsTheme.BORDER_CARD);
            g2.drawRect(padL, padT, pw, ph);

            int idx = 0;
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            for (DeviceMetadata d : devs) {
                if (!d.isPowerConfigured() || idx >= shown) continue;
                int bh = (int) Math.round((d.currentPowerW / maxW) * (ph - 8));
                int bx = padL + 6 + idx * (pw / shown);
                int by = padT + ph - bh;
                g2.setColor(d.powerType == PowerType.DC ? BmsTheme.DC_BLUE : BmsTheme.AC_ORANGE);
                g2.fillRect(bx, by, barW, bh);
                g2.setColor(BmsTheme.TEXT_PRIMARY);
                String shortName = d.deviceName.length() > 8 ? d.deviceName.substring(0, 8) : d.deviceName;
                g2.drawString(shortName, bx, padT + ph + 13);
                g2.drawString(String.format("%.0fW", d.currentPowerW), bx, Math.max(padT + 10, by - 2));
                idx++;
            }
        }
    }

    public static class PowerLineChartPanel extends JPanel {
        private final BmsDataService bms;

        public PowerLineChartPanel(BmsDataService bms) {
            this.bms = bms;
            setBackground(BmsTheme.BG_CARD);
            setBorder(BorderFactory.createTitledBorder("AC, DC & Total Power Over Time (W)"));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            List<BmsDataService.HistoryPoint> pts = bms.getHistory();
            int padL = 44, padR = 14, padT = 32, padB = 24;
            int pw = Math.max(20, getWidth() - padL - padR);
            int ph = Math.max(20, getHeight() - padT - padB);

            g2.setColor(BmsTheme.BORDER_CARD);
            g2.drawRect(padL, padT, pw, ph);

            if (pts.size() < 2) {
                g2.setColor(BmsTheme.TEXT_MUTED);
                g2.drawString("Start simulation to record power history...", padL + 16, padT + ph / 2);
                return;
            }

            double maxP = 50.0;
            for (BmsDataService.HistoryPoint p : pts) {
                if (p.totalPowerW > maxP) maxP = p.totalPowerW;
            }

            drawLine(g2, pts, padL, padT, pw, ph, maxP, BmsTheme.TEXT_PRIMARY, 0);
            drawLine(g2, pts, padL, padT, pw, ph, maxP, BmsTheme.AC_ORANGE, 1);
            drawLine(g2, pts, padL, padT, pw, ph, maxP, BmsTheme.DC_BLUE, 2);

            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            g2.setColor(BmsTheme.TEXT_PRIMARY); g2.drawString("Total", padL + 4, 24);
            g2.setColor(BmsTheme.AC_ORANGE); g2.drawString("AC", padL + 48, 24);
            g2.setColor(BmsTheme.DC_BLUE); g2.drawString("DC", padL + 78, 24);
            g2.setColor(BmsTheme.TEXT_MUTED);
            g2.drawString(String.format("%.0f W", maxP), 4, padT + 10);
        }

        private void drawLine(Graphics2D g2, List<BmsDataService.HistoryPoint> pts,
                              int padL, int padT, int pw, int ph, double maxP, Color c, int field) {
            g2.setColor(c);
            g2.setStroke(new BasicStroke(2.0f));
            int n = pts.size();
            for (int i = 1; i < n; i++) {
                double v0 = field == 0 ? pts.get(i - 1).totalPowerW : (field == 1 ? pts.get(i - 1).acPowerW : pts.get(i - 1).dcPowerW);
                double v1 = field == 0 ? pts.get(i).totalPowerW : (field == 1 ? pts.get(i).acPowerW : pts.get(i).dcPowerW);
                int x0 = padL + ((i - 1) * pw) / (n - 1);
                int x1 = padL + (i * pw) / (n - 1);
                int y0 = padT + ph - (int) Math.round((v0 / maxP) * ph);
                int y1 = padT + ph - (int) Math.round((v1 / maxP) * ph);
                g2.drawLine(x0, y0, x1, y1);
            }
        }
    }

    public static class AcDcComparisonBarPanel extends JPanel {
        private final BmsDataService bms;

        public AcDcComparisonBarPanel(BmsDataService bms) {
            this.bms = bms;
            setBackground(BmsTheme.BG_CARD);
            setBorder(BorderFactory.createTitledBorder("AC vs. DC Instantaneous Power Comparison (W)"));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            double ac = bms.getTotalAcPowerW();
            double dc = bms.getTotalDcPowerW();
            double max = Math.max(10.0, Math.max(ac, dc));

            int padL = 50, padT = 30, padB = 30;
            int ph = Math.max(20, getHeight() - padT - padB);
            int pw = Math.max(40, getWidth() - padL - 20);
            int bw = Math.min(80, pw / 3);

            int acH = (int) Math.round((ac / max) * (ph - 10));
            int dcH = (int) Math.round((dc / max) * (ph - 10));

            int xAc = padL + pw / 4 - bw / 2;
            int xDc = padL + (3 * pw) / 4 - bw / 2;

            g2.setColor(BmsTheme.AC_ORANGE);
            g2.fillRect(xAc, padT + ph - acH, bw, acH);
            g2.setColor(BmsTheme.DC_BLUE);
            g2.fillRect(xDc, padT + ph - dcH, bw, dcH);

            g2.setColor(BmsTheme.TEXT_PRIMARY);
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            g2.drawString(String.format("AC: %.1f W", ac), xAc, padT + ph + 16);
            g2.drawString(String.format("DC: %.1f W", dc), xDc, padT + ph + 16);
        }
    }
}
