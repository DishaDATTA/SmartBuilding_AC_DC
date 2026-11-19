package com.esisar.smartbuilding.ui;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight Swing multi-series historical chart for Lux, Temperature, Humidity, and Power.
 */
public class HistoryChartPanel extends JPanel {
    public static class Sample {
        public final double timeMin;
        public final double lux;
        public final double tempC;
        public final double rhPct;
        public final double powerW;

        public Sample(double timeMin, double lux, double tempC, double rhPct, double powerW) {
            this.timeMin = timeMin;
            this.lux = lux;
            this.tempC = tempC;
            this.rhPct = rhPct;
            this.powerW = powerW;
        }
    }

    private final List<Sample> samples = new ArrayList<>();
    private static final int MAX_SAMPLES = 240;

    public HistoryChartPanel() {
        setPreferredSize(new Dimension(600, 190));
        setBackground(Color.WHITE);
    }

    public void addSample(Sample s) {
        if (samples.size() >= MAX_SAMPLES) {
            samples.remove(0);
        }
        samples.add(s);
        repaint();
    }

    public void clear() {
        samples.clear();
        repaint();
    }

    public void exportPng(File file) throws IOException {
        int w = Math.max(600, getWidth());
        int h = Math.max(220, getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        setSize(w, h);
        paint(g2);
        g2.dispose();
        ImageIO.write(img, "png", file);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int padL = 45, padR = 15, padT = 38, padB = 24;
        int plotW = Math.max(10, w - padL - padR);
        int plotH = Math.max(10, h - padT - padB);

        // Axes & grid
        g2.setColor(new Color(235, 238, 242));
        for (int i = 0; i <= 4; i++) {
            int y = padT + (i * plotH) / 4;
            g2.drawLine(padL, y, padL + plotW, y);
        }
        g2.setColor(Color.DARK_GRAY);
        g2.drawRect(padL, padT, plotW, plotH);

        // Legend (positioned cleanly below titled border)
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        drawLegendItem(g2, padL + 5, 28, new Color(245, 158, 11), "Lux (norm)");
        drawLegendItem(g2, padL + 95, 28, new Color(220, 38, 38), "Temp (°C / 40)");
        drawLegendItem(g2, padL + 210, 28, new Color(37, 99, 235), "RH (% / 100)");
        drawLegendItem(g2, padL + 310, 28, new Color(124, 58, 237), "Power (W / 2000)");

        if (samples.size() < 2) {
            g2.setColor(Color.GRAY);
            g2.drawString("Start simulation to record historical measurements...", padL + 20, padT + plotH / 2);
            return;
        }

        double maxLux = 1000.0;
        for (Sample s : samples) {
            if (s.lux > maxLux) maxLux = s.lux;
        }

        drawSeries(g2, padL, padT, plotW, plotH, new Color(245, 158, 11), maxLux, 0);
        drawSeries(g2, padL, padT, plotW, plotH, new Color(220, 38, 38), 40.0, 1);
        drawSeries(g2, padL, padT, plotW, plotH, new Color(37, 99, 235), 100.0, 2);
        drawSeries(g2, padL, padT, plotW, plotH, new Color(124, 58, 237), 2000.0, 3);

        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        g2.drawString(String.format("%.1f min", samples.get(0).timeMin), padL, h - 6);
        g2.drawString(String.format("%.1f min", samples.get(samples.size() - 1).timeMin), padL + plotW - 45, h - 6);
    }

    private void drawLegendItem(Graphics2D g2, int x, int y, Color c, String label) {
        g2.setColor(c);
        g2.fillRect(x, y - 8, 10, 8);
        g2.setColor(Color.DARK_GRAY);
        g2.drawString(label, x + 14, y);
    }

    private void drawSeries(Graphics2D g2, int padL, int padT, int plotW, int plotH,
                            Color color, double scaleMax, int fieldIdx) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2.0f));
        int n = samples.size();
        for (int i = 1; i < n; i++) {
            double v0 = getField(samples.get(i - 1), fieldIdx);
            double v1 = getField(samples.get(i), fieldIdx);
            int x0 = padL + ((i - 1) * plotW) / (n - 1);
            int x1 = padL + (i * plotW) / (n - 1);
            int y0 = padT + plotH - (int) Math.round(Math.min(1.0, Math.max(0.0, v0 / scaleMax)) * plotH);
            int y1 = padT + plotH - (int) Math.round(Math.min(1.0, Math.max(0.0, v1 / scaleMax)) * plotH);
            g2.drawLine(x0, y0, x1, y1);
        }
    }

    private double getField(Sample s, int idx) {
        switch (idx) {
            case 0: return s.lux;
            case 1: return s.tempC;
            case 2: return s.rhPct;
            default: return s.powerW;
        }
    }
}
