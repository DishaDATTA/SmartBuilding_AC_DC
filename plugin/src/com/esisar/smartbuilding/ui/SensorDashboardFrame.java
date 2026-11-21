package com.esisar.smartbuilding.ui;

import com.esisar.smartbuilding.sim.BuildingPhysicsEngine;
import com.esisar.smartbuilding.sim.HomeModelExtractor;
import com.esisar.smartbuilding.sim.RoomEnvironmentState;
import com.esisar.smartbuilding.sim.SensorType;
import com.esisar.smartbuilding.sim.VirtualSensor;
import com.eteks.sweethome3d.model.CollectionEvent;
import com.eteks.sweethome3d.model.CollectionListener;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Interactive Smart Building Sensor Dashboard & Dynamic Environmental Simulation UI.
 */
public class SensorDashboardFrame extends JFrame {
    private final Home home;
    private final UserPreferences preferences;
    private final BuildingPhysicsEngine engine = new BuildingPhysicsEngine();
    private Map<String, RoomEnvironmentState> rooms;
    private List<VirtualSensor> sensors;
    private final List<String> csvRows = new ArrayList<>();

    private final Timer simTimer;
    private boolean running = false;
    private double simSpeedFactor = 60.0; // 1 real sec = 60 sim sec (1 min)
    private int customSensorSeq = 100;

    // UI components
    private JComboBox<String> roomSelector;
    private JLabel lblLux, lblInTemp, lblOutTemp, lblRh, lblOcc, lblLightW, lblHvacW, lblTotalW, lblEnergy;
    private JSlider sldTimeOfDay, sldOutTemp, sldOutRh, sldOutLux;
    private JCheckBox chkAutoLuxOverride, chkOccupied, chkAutoLight, chkHvac, chkLights, chkWinOpen, chkBlinds, chkAppliances;
    private JComboBox<String> cmbSpeed;
    private JComboBox<SensorType> cmbAddSensorType;
    private DefaultTableModel sensorTableModel;
    private JTable sensorTable;
    private HistoryChartPanel chartPanel;

    public SensorDashboardFrame(Home home, UserPreferences preferences) {
        super("Smart Building Sensor Dashboard & Simulation");
        this.home = home;
        this.preferences = preferences;
        initModel();
        initUi();
        refreshAllViews();

        simTimer = new Timer(500, e -> stepSimulation(0.5 * simSpeedFactor));

        // Live sync when user drags/drops/deletes sensors or actuators in Sweet Home 3D
        home.addFurnitureListener(new CollectionListener<HomePieceOfFurniture>() {
            @Override
            public void collectionChanged(CollectionEvent<HomePieceOfFurniture> ev) {
                syncSensorsFromHome();
            }
        });
    }

    private void syncSensorsFromHome() {
        this.sensors = HomeModelExtractor.extractPlacedSensors(home, rooms);
        updateSensorReadings();
        refreshAllViews();
    }

    private void initModel() {
        this.rooms = HomeModelExtractor.extractRooms(home);
        this.sensors = HomeModelExtractor.extractPlacedSensors(home, rooms);
        this.csvRows.clear();
        this.csvRows.add("sim_time_sec,time_of_day_h,room,outdoor_lux,outdoor_temp_c,outdoor_rh_pct,"
            + "indoor_lux,indoor_temp_c,indoor_rh_pct,occupied,windows_open,blinds_closed,"
            + "lighting_w,hvac_w,appliance_w,total_power_w,cumulative_kwh");
        engine.simulationTimeSec = 0.0;
        for (RoomEnvironmentState r : rooms.values()) {
            engine.stepRoom(r, 0.001);
        }
        updateSensorReadings();
    }

    private void initUi() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1080, 740);
        setLayout(new BorderLayout(8, 8));

        // Top: Simulation Controls + Room Selector
        JPanel topPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        topPanel.setBorder(BorderFactory.createEmptyBorder(6, 8, 2, 8));

        JPanel simBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        JButton btnStart = new JButton("Start");
        JButton btnPause = new JButton("Pause");
        JButton btnReset = new JButton("Reset");
        JButton btnExport = new JButton("Export CSV");
        JButton btnExportPng = new JButton("Export Chart PNG");
        JButton btnMarkers = new JButton("Place 3D Markers");
        cmbSpeed = new JComboBox<>(new String[]{"1x (Real-time)", "60x (1 min/s)", "300x (5 min/s)"});
        cmbSpeed.setSelectedIndex(1);

        btnStart.addActionListener(e -> { running = true; simTimer.start(); });
        btnPause.addActionListener(e -> { running = false; simTimer.stop(); });
        btnReset.addActionListener(e -> resetSimulation());
        btnExport.addActionListener(e -> exportCsv());
        btnExportPng.addActionListener(e -> exportChartPng());
        btnMarkers.addActionListener(e -> placeMarkersInHome());
        cmbSpeed.addActionListener(e -> {
            int idx = cmbSpeed.getSelectedIndex();
            simSpeedFactor = (idx == 0) ? 1.0 : (idx == 1 ? 60.0 : 300.0);
        });

        simBar.add(btnStart);
        simBar.add(btnPause);
        simBar.add(btnReset);
        simBar.add(new JLabel("Speed:"));
        simBar.add(cmbSpeed);
        simBar.add(btnMarkers);
        simBar.add(btnExport);
        simBar.add(btnExportPng);

        // Scenario presets
        JButton btnScen1 = new JButton("Scenario 1: Daylight");
        JButton btnScen2 = new JButton("Scenario 2: Ventilation");
        JButton btnScen3 = new JButton("Scenario 3: Occupancy Light");
        btnScen1.addActionListener(e -> applyScenario1());
        btnScen2.addActionListener(e -> applyScenario2());
        btnScen3.addActionListener(e -> applyScenario3());
        simBar.add(btnScen1);
        simBar.add(btnScen2);
        simBar.add(btnScen3);

        // KPI Grid
        JPanel kpiPanel = new JPanel(new GridLayout(1, 9, 6, 4));
        kpiPanel.setBorder(BorderFactory.createTitledBorder("Selected Room Live KPIs"));
        lblLux = createKpiLabel("Lux", "0 lx");
        lblInTemp = createKpiLabel("Indoor T", "21.0 °C");
        lblOutTemp = createKpiLabel("Outdoor T", "18.0 °C");
        lblRh = createKpiLabel("Humidity", "50.0 %");
        lblOcc = createKpiLabel("Occupied", "false");
        lblLightW = createKpiLabel("Lighting", "0 W");
        lblHvacW = createKpiLabel("HVAC", "0 W");
        lblTotalW = createKpiLabel("Total P", "0 W");
        lblEnergy = createKpiLabel("Energy", "0.000 kWh");
        kpiPanel.add(lblLux);
        kpiPanel.add(lblInTemp);
        kpiPanel.add(lblOutTemp);
        kpiPanel.add(lblRh);
        kpiPanel.add(lblOcc);
        kpiPanel.add(lblLightW);
        kpiPanel.add(lblHvacW);
        kpiPanel.add(lblTotalW);
        kpiPanel.add(lblEnergy);

        topPanel.add(simBar);
        topPanel.add(kpiPanel);
        add(topPanel, BorderLayout.NORTH);

        // Center: Sensor Table + Historical Chart
        JPanel centerPanel = new JPanel(new BorderLayout(6, 6));
        String[] cols = {"ID", "Type", "Room", "X (m)", "Y (m)", "Z (m)", "Value", "Unit", "Sim Time (s)", "Interval (s)"};
        sensorTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        sensorTable = new JTable(sensorTableModel);
        JScrollPane tableScroll = new JScrollPane(sensorTable);

        chartPanel = new HistoryChartPanel();
        chartPanel.setBorder(BorderFactory.createTitledBorder("Historical Measurements (Selected Room)"));
        centerPanel.add(tableScroll, BorderLayout.CENTER);
        centerPanel.add(chartPanel, BorderLayout.SOUTH);
        add(centerPanel, BorderLayout.CENTER);

        // Right: Environmental & Room Controls + Add/Remove Sensor
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new GridLayout(0, 1, 4, 4));
        rightPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 8));

        roomSelector = new JComboBox<>(rooms.keySet().toArray(new String[0]));
        roomSelector.addActionListener(e -> syncRoomControlsFromState());

        sldTimeOfDay = new JSlider(0, 24, 12);
        sldTimeOfDay.setMajorTickSpacing(6);
        sldTimeOfDay.setPaintTicks(true);
        sldTimeOfDay.setPaintLabels(true);
        sldTimeOfDay.addChangeListener(e -> {
            engine.timeOfDayHours = sldTimeOfDay.getValue();
            recalculateImmediate();
        });

        chkAutoLuxOverride = new JCheckBox("Manual Outdoor Lux Override", false);
        sldOutLux = new JSlider(0, 80000, 30000);
        chkAutoLuxOverride.addActionListener(e -> {
            engine.outdoorLuxOverride = chkAutoLuxOverride.isSelected() ? sldOutLux.getValue() : -1.0;
            recalculateImmediate();
        });
        sldOutLux.addChangeListener(e -> {
            if (chkAutoLuxOverride.isSelected()) {
                engine.outdoorLuxOverride = sldOutLux.getValue();
                recalculateImmediate();
            }
        });

        sldOutTemp = new JSlider(-5, 40, 18);
        sldOutTemp.setMajorTickSpacing(15);
        sldOutTemp.setPaintTicks(true);
        sldOutTemp.setPaintLabels(true);
        sldOutTemp.addChangeListener(e -> {
            engine.outdoorTempC = sldOutTemp.getValue();
            refreshAllViews();
        });

        sldOutRh = new JSlider(10, 95, 55);
        sldOutRh.setMajorTickSpacing(25);
        sldOutRh.setPaintTicks(true);
        sldOutRh.setPaintLabels(true);
        sldOutRh.addChangeListener(e -> {
            engine.outdoorRhPct = sldOutRh.getValue();
            refreshAllViews();
        });

        chkOccupied = new JCheckBox("Room Occupied");
        chkAutoLight = new JCheckBox("Auto-Lighting (<300 lx)", true);
        chkHvac = new JCheckBox("HVAC Active (21.5 °C)");
        chkLights = new JCheckBox("Artificial Lights ON");
        chkWinOpen = new JCheckBox("Windows Open");
        chkBlinds = new JCheckBox("Blinds / Shading Closed");
        chkAppliances = new JCheckBox("Appliances ON");

        chkOccupied.addActionListener(e -> { getSelectedRoom().occupied = chkOccupied.isSelected(); recalculateImmediate(); });
        chkAutoLight.addActionListener(e -> { getSelectedRoom().autoLightingEnabled = chkAutoLight.isSelected(); recalculateImmediate(); });
        chkHvac.addActionListener(e -> { getSelectedRoom().hvacOn = chkHvac.isSelected(); recalculateImmediate(); });
        chkLights.addActionListener(e -> {
            RoomEnvironmentState r = getSelectedRoom();
            r.autoLightingEnabled = false;
            chkAutoLight.setSelected(false);
            r.setAllLightsOn(chkLights.isSelected());
            recalculateImmediate();
        });
        chkWinOpen.addActionListener(e -> { getSelectedRoom().setAllWindowsOpen(chkWinOpen.isSelected()); recalculateImmediate(); });
        chkBlinds.addActionListener(e -> { getSelectedRoom().setAllBlindsClosed(chkBlinds.isSelected()); recalculateImmediate(); });
        chkAppliances.addActionListener(e -> {
            RoomEnvironmentState r = getSelectedRoom();
            for (RoomEnvironmentState.ApplianceState a : r.appliances) a.on = chkAppliances.isSelected();
            recalculateImmediate();
        });

        // Add/Remove sensor bar
        JPanel sensorCrud = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        cmbAddSensorType = new JComboBox<>(SensorType.values());
        JButton btnAddSensor = new JButton("+ Sensor");
        JButton btnRemoveSensor = new JButton("- Remove");
        btnAddSensor.addActionListener(e -> addSensorToSelectedRoom());
        btnRemoveSensor.addActionListener(e -> removeSelectedSensor());
        sensorCrud.add(cmbAddSensorType);
        sensorCrud.add(btnAddSensor);
        sensorCrud.add(btnRemoveSensor);

        rightPanel.add(new JLabel("Active Room:"));
        rightPanel.add(roomSelector);
        rightPanel.add(new JLabel("Time of Day (h):"));
        rightPanel.add(sldTimeOfDay);
        rightPanel.add(chkAutoLuxOverride);
        rightPanel.add(sldOutLux);
        rightPanel.add(new JLabel("Outdoor Temp (°C):"));
        rightPanel.add(sldOutTemp);
        rightPanel.add(new JLabel("Outdoor RH (%):"));
        rightPanel.add(sldOutRh);
        rightPanel.add(chkOccupied);
        rightPanel.add(chkAutoLight);
        rightPanel.add(chkHvac);
        rightPanel.add(chkLights);
        rightPanel.add(chkWinOpen);
        rightPanel.add(chkBlinds);
        rightPanel.add(chkAppliances);
        rightPanel.add(sensorCrud);

        add(rightPanel, BorderLayout.EAST);
        syncRoomControlsFromState();
    }

    private JLabel createKpiLabel(String title, String val) {
        JLabel lbl = new JLabel("<html><center><small>" + title + "</small><br><b>" + val + "</b></center></html>");
        lbl.setBorder(BorderFactory.createEtchedBorder());
        lbl.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        return lbl;
    }

    private RoomEnvironmentState getSelectedRoom() {
        String name = (roomSelector != null) ? (String) roomSelector.getSelectedItem() : null;
        if (name != null && rooms.containsKey(name)) return rooms.get(name);
        return rooms.values().iterator().next();
    }

    private void syncRoomControlsFromState() {
        RoomEnvironmentState r = getSelectedRoom();
        chkOccupied.setSelected(r.occupied);
        chkAutoLight.setSelected(r.autoLightingEnabled);
        chkHvac.setSelected(r.hvacOn);
        boolean anyLight = false;
        for (RoomEnvironmentState.LightState l : r.lights) if (l.on) anyLight = true;
        chkLights.setSelected(anyLight);
        chkWinOpen.setSelected(r.hasAnyOpenWindow());
        boolean anyBlind = false;
        for (RoomEnvironmentState.WindowState w : r.windows) if (w.blindsClosed) anyBlind = true;
        chkBlinds.setSelected(anyBlind);
        boolean anyApp = false;
        for (RoomEnvironmentState.ApplianceState a : r.appliances) if (a.on) anyApp = true;
        chkAppliances.setSelected(anyApp);
        refreshAllViews();
    }

    private void stepSimulation(double dtSec) {
        engine.simulationTimeSec += dtSec;
        for (RoomEnvironmentState r : rooms.values()) {
            engine.stepRoom(r, dtSec);
            csvRows.add(String.format(Locale.US,
                "%.1f,%.2f,%s,%.1f,%.2f,%.2f,%.1f,%.2f,%.2f,%b,%b,%b,%.1f,%.1f,%.1f,%.1f,%.5f",
                engine.simulationTimeSec, engine.timeOfDayHours, r.roomName.replace(",", " "),
                engine.getEffectiveOutdoorLux(), engine.outdoorTempC, engine.outdoorRhPct,
                r.indoorLux, r.indoorTempC, r.indoorRhPct, r.occupied, r.hasAnyOpenWindow(),
                !r.windows.isEmpty() && r.windows.get(0).blindsClosed,
                r.lightingPowerW, r.hvacPowerW, r.appliancePowerW, r.totalPowerW, r.cumulativeEnergyKwh));
        }
        updateSensorReadings();
        RoomEnvironmentState sel = getSelectedRoom();
        chartPanel.addSample(new HistoryChartPanel.Sample(
            engine.simulationTimeSec / 60.0, sel.indoorLux, sel.indoorTempC, sel.indoorRhPct, sel.totalPowerW));
        refreshAllViews();
    }

    private void recalculateImmediate() {
        for (RoomEnvironmentState r : rooms.values()) {
            engine.stepRoom(r, 0.001);
        }
        updateSensorReadings();
        refreshAllViews();
    }

    private void updateSensorReadings() {
        for (VirtualSensor s : sensors) {
            RoomEnvironmentState r = rooms.get(s.getRoomName());
            if (r == null) continue;
            s.setTimestampSec(engine.simulationTimeSec);
            switch (s.getType()) {
                case LUX:
                    s.setCurrentValue(engine.computeSensorLux(r, s.getXCm(), s.getYCm()));
                    break;
                case TEMPERATURE:
                    s.setCurrentValue(r.indoorTempC);
                    break;
                case HUMIDITY:
                    s.setCurrentValue(r.indoorRhPct);
                    break;
                case OCCUPANCY:
                    s.setCurrentValue(r.occupied ? 1.0 : 0.0);
                    break;
                case POWER:
                    s.setCurrentValue(r.totalPowerW);
                    break;
            }
        }
    }

    private void refreshAllViews() {
        RoomEnvironmentState r = getSelectedRoom();
        lblLux.setText(String.format("<html><center><small>Lux</small><br><b>%.0f lx</b></center></html>", r.indoorLux));
        lblInTemp.setText(String.format("<html><center><small>Indoor T</small><br><b>%.2f °C</b></center></html>", r.indoorTempC));
        lblOutTemp.setText(String.format("<html><center><small>Outdoor T</small><br><b>%.1f °C</b></center></html>", engine.outdoorTempC));
        lblRh.setText(String.format("<html><center><small>Humidity</small><br><b>%.1f %%</b></center></html>", r.indoorRhPct));
        lblOcc.setText("<html><center><small>Occupied</small><br><b>" + r.occupied + "</b></center></html>");
        lblLightW.setText(String.format("<html><center><small>Lighting</small><br><b>%.0f W</b></center></html>", r.lightingPowerW));
        lblHvacW.setText(String.format("<html><center><small>HVAC</small><br><b>%.0f W</b></center></html>", r.hvacPowerW));
        lblTotalW.setText(String.format("<html><center><small>Total P</small><br><b>%.0f W</b></center></html>", r.totalPowerW));
        lblEnergy.setText(String.format("<html><center><small>Energy</small><br><b>%.4f kWh</b></center></html>", r.cumulativeEnergyKwh));

        sensorTableModel.setRowCount(0);
        for (VirtualSensor s : sensors) {
            sensorTableModel.addRow(new Object[]{
                s.getId(), s.getType().name(), s.getRoomName(),
                String.format(Locale.US, "%.2f", s.getXCm() / 100.0),
                String.format(Locale.US, "%.2f", s.getYCm() / 100.0),
                String.format(Locale.US, "%.2f", s.getZCm() / 100.0),
                String.format(Locale.US, "%.2f", s.getCurrentValue()),
                s.getUnit(),
                String.format(Locale.US, "%.1f", s.getTimestampSec()),
                String.format(Locale.US, "%.1f", s.getUpdateIntervalSec())
            });
        }
    }

    private void addSensorToSelectedRoom() {
        RoomEnvironmentState r = getSelectedRoom();
        SensorType type = (SensorType) cmbAddSensorType.getSelectedItem();
        HomeModelExtractor.placeSensorInHome(home, preferences, type, r.centerXCm, r.centerYCm, 140f);
        syncSensorsFromHome();
    }

    private void removeSelectedSensor() {
        int row = sensorTable.getSelectedRow();
        if (row >= 0 && row < sensors.size()) {
            VirtualSensor target = sensors.get(row);
            for (HomePieceOfFurniture p : new ArrayList<>(home.getFurniture())) {
                if (HomeModelExtractor.detectSensorType(p) == target.getType()
                        && Math.abs(p.getX() - target.getXCm()) < 1.0f
                        && Math.abs(p.getY() - target.getYCm()) < 1.0f) {
                    home.deletePieceOfFurniture(p);
                    break;
                }
            }
            syncSensorsFromHome();
        }
    }

    private void placeMarkersInHome() {
        syncSensorsFromHome();
        JOptionPane.showMessageDialog(this, "Synced " + sensors.size() + " catalog sensor(s) from your building.\n"
            + "Tip: Drag sensors/actuators directly from the 'Smart Sensors' & 'Smart Actuators' catalog folders!");
    }

    private void resetSimulation() {
        simTimer.stop();
        running = false;
        chartPanel.clear();
        initModel();
        syncRoomControlsFromState();
    }

    private void applyScenario1() {
        // Scenario 1: Daylight simulation in Living Room
        selectRoomIfPresent("Living Room");
        RoomEnvironmentState r = getSelectedRoom();
        r.occupied = false;
        r.autoLightingEnabled = false;
        r.setAllLightsOn(false);
        r.setAllBlindsClosed(false);
        chkAutoLuxOverride.setSelected(false);
        engine.outdoorLuxOverride = -1.0;
        sldTimeOfDay.setValue(12);
        engine.timeOfDayHours = 12.0;
        syncRoomControlsFromState();
        recalculateImmediate();
    }

    private void applyScenario2() {
        // Scenario 2: Window ventilation in Bedroom 1 (25C inside, 18C outside)
        selectRoomIfPresent("Bedroom 1");
        RoomEnvironmentState r = getSelectedRoom();
        r.indoorTempC = 25.0;
        r.hvacOn = false;
        r.setAllWindowsOpen(false);
        sldOutTemp.setValue(18);
        engine.outdoorTempC = 18.0;
        syncRoomControlsFromState();
        recalculateImmediate();
    }

    private void applyScenario3() {
        // Scenario 3: Occupancy-based lighting under low ambient lux
        selectRoomIfPresent("Living Room");
        RoomEnvironmentState r = getSelectedRoom();
        r.occupied = true;
        r.autoLightingEnabled = true;
        sldTimeOfDay.setValue(20);
        engine.timeOfDayHours = 20.0;
        chkAutoLuxOverride.setSelected(false);
        engine.outdoorLuxOverride = -1.0;
        syncRoomControlsFromState();
        recalculateImmediate();
    }

    private void selectRoomIfPresent(String name) {
        for (int i = 0; i < roomSelector.getItemCount(); i++) {
            if (name.equalsIgnoreCase(roomSelector.getItemAt(i))) {
                roomSelector.setSelectedIndex(i);
                return;
            }
        }
    }

    private void exportChartPng() {
        File defaultDir = new File("C:\\Users\\KIIT\\Documents\\Sweet Home 3D\\SmartBuilding_AC_DC\\plots");
        if (!defaultDir.exists()) defaultDir.mkdirs();
        JFileChooser fc = new JFileChooser(defaultDir);
        fc.setSelectedFile(new File(defaultDir, "dashboard_chart.png"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                chartPanel.exportPng(fc.getSelectedFile());
                JOptionPane.showMessageDialog(this, "Exported chart image to:\n" + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Chart export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void exportCsv() {
        File defaultDir = new File("C:\\Users\\KIIT\\Documents\\Sweet Home 3D\\SmartBuilding_AC_DC\\simulation\\results");
        if (!defaultDir.exists()) defaultDir.mkdirs();
        JFileChooser fc = new JFileChooser(defaultDir);
        fc.setSelectedFile(new File(defaultDir, "simulation_log.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(fc.getSelectedFile()))) {
                for (String row : csvRows) {
                    pw.println(row);
                }
                JOptionPane.showMessageDialog(this, "Exported " + (csvRows.size() - 1) + " rows to:\n" + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
