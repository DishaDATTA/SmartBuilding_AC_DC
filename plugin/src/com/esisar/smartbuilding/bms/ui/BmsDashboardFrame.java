package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.io.JltfExporter;
import com.eteks.sweethome3d.model.Home;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Locale;

/**
 * Main 6-tab Smart Building Monitoring Dashboard (BMS) window.
 */
public class BmsDashboardFrame extends JFrame implements BmsDataService.BmsListener {
    private final BmsDataService bms;
    private final OverviewPanel overviewPanel;
    private final EnergyMonitoringPanel energyPanel;
    private final EnvironmentalMonitoringPanel envPanel;
    private final DeviceMonitoringPanel devicePanel;
    private final AlertsPanel alertsPanel;
    private final SimulationControlsPanel simPanel;

    private final Timer simTimer;
    private double simSpeedFactor = 60.0;
    private final JLabel lblSimClock = new JLabel("Sim Time: 0.0 min | Status: Paused");

    private final boolean ownsService;

    public BmsDashboardFrame(Home home) {
        this(new BmsDataService(home), true);
    }

    public BmsDashboardFrame(BmsDataService sharedBms) {
        this(sharedBms, false);
    }

    private BmsDashboardFrame(BmsDataService bmsService, boolean ownsService) {
        super("Smart Building Monitoring Dashboard (BMS)");
        this.bms = bmsService;
        this.ownsService = ownsService;
        this.bms.addListener(this);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new java.awt.Dimension(920, 600));
        setLayout(new BorderLayout());

        // Top industrial header bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(0x0F, 0x17, 0x2A));
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        JLabel title = new JLabel("Smart Building BMS  |  AC / DC Distribution & Environmental Monitoring");
        title.setForeground(Color.WHITE);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));

        JPanel quickBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickBtns.setOpaque(false);
        lblSimClock.setForeground(new Color(0xCB, 0xD5, 0xE1));
        JButton btnStart = new JButton("Start");
        JButton btnPause = new JButton("Pause");
        JButton btnSync = new JButton("Sync Home");
        JButton btnExportJltf = new JButton("Export .jltf");
        btnStart.addActionListener(e -> startSim());
        btnPause.addActionListener(e -> pauseSim());
        btnSync.addActionListener(e -> bms.syncWithHome());
        btnExportJltf.addActionListener(e -> JltfExporter.exportWithDialog(this, bms));
        quickBtns.add(lblSimClock);
        quickBtns.add(btnStart);
        quickBtns.add(btnPause);
        quickBtns.add(btnSync);
        quickBtns.add(btnExportJltf);

        topBar.add(title, BorderLayout.WEST);
        topBar.add(quickBtns, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 6 BMS Tabs
        overviewPanel = new OverviewPanel(bms);
        energyPanel = new EnergyMonitoringPanel(bms);
        envPanel = new EnvironmentalMonitoringPanel(bms);
        devicePanel = new DeviceMonitoringPanel(bms);
        alertsPanel = new AlertsPanel(bms);
        simPanel = new SimulationControlsPanel(
            bms, this::startSim, this::pauseSim, this::resetSim,
            speed -> this.simSpeedFactor = speed
        );

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        tabs.addTab("1. Overview", overviewPanel);
        tabs.addTab("2. Energy Monitoring (AC/DC)", energyPanel);
        tabs.addTab("3. Environmental Monitoring", envPanel);
        tabs.addTab("4. Device Monitoring", devicePanel);
        tabs.addTab("5. Alerts & Events", alertsPanel);
        tabs.addTab("6. Simulation Controls", simPanel);
        add(tabs, BorderLayout.CENTER);

        simTimer = new Timer(500, e -> bms.stepSimulation(0.5 * simSpeedFactor));
        bms.stepSimulation(0.01);
        onBmsUpdated();
    }

    private void startSim() {
        simTimer.start();
        updateClockLabel();
    }

    private void pauseSim() {
        simTimer.stop();
        updateClockLabel();
    }

    private void resetSim() {
        simTimer.stop();
        bms.resetSimulation();
        updateClockLabel();
    }

    private void updateClockLabel() {
        lblSimClock.setText(String.format(Locale.US, "Sim Time: %.1f min | %s",
            bms.getPhysics().simulationTimeSec / 60.0,
            simTimer.isRunning() ? "Running (" + (int) simSpeedFactor + "x)" : "Paused"));
    }

    @Override
    public void onBmsUpdated() {
        updateClockLabel();
        overviewPanel.refresh();
        energyPanel.refresh();
        envPanel.refresh();
        devicePanel.refresh();
        alertsPanel.refresh();
        simPanel.refreshLists();
    }

    @Override
    public void dispose() {
        simTimer.stop();
        bms.removeListener(this);
        if (ownsService) {
            bms.dispose();
        }
        super.dispose();
    }
}
