package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.AutomationRuleEngine;
import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceCategory;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.bms.DeviceStatus;
import com.esisar.smartbuilding.sim.RoomEnvironmentState;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Tab 6: Interactive Simulation Controls — Environmental inputs, AC/DC supply switches,
 * automation rules, and manual device overrides.
 */
public class SimulationControlsPanel extends JPanel {
    private final BmsDataService bms;
    private final Runnable onStart, onPause, onReset;
    private final java.util.function.DoubleConsumer onSpeedChange;

    private final JComboBox<String> cmbRoom = new JComboBox<>();
    private final JCheckBox chkRoomOccupied = new JCheckBox("Room Occupied");
    private final JSlider sldOutTemp = new JSlider(-5, 40, 18);
    private final JSlider sldOutRh = new JSlider(10, 95, 55);
    private final JSlider sldTimeOfDay = new JSlider(0, 24, 12);

    private final JCheckBox chkAcSupply = new JCheckBox("AC Supply Available (230V)", true);
    private final JCheckBox chkDcSupply = new JCheckBox("DC Supply Available (24/48V)", true);
    private final JSpinner spnPowerLimit = new JSpinner(new SpinnerNumberModel(3500, 100, 20000, 100));

    private final JCheckBox chkRuleOccLight = new JCheckBox("Occupancy turns ON lighting", true);
    private final JCheckBox chkRuleUnoccOff = new JCheckBox("Unoccupied turns OFF lighting after delay", true);
    private final JCheckBox chkRuleTempHvac = new JCheckBox("High temp activates HVAC", true);
    private final JCheckBox chkRuleLowLux = new JCheckBox("Low lux activates lighting", true);

    private final JComboBox<String> cmbDevice = new JComboBox<>();
    private final JCheckBox chkDevOverride = new JCheckBox("Manual Override");
    private final JCheckBox chkDevOn = new JCheckBox("Device ON", true);
    private final JCheckBox chkDevOffline = new JCheckBox("Simulate Offline", false);
    private final JSlider sldDim = new JSlider(0, 100, 100);

    public SimulationControlsPanel(BmsDataService bms, Runnable onStart, Runnable onPause,
                                   Runnable onReset, java.util.function.DoubleConsumer onSpeedChange) {
        this.bms = bms;
        this.onStart = onStart;
        this.onPause = onPause;
        this.onReset = onReset;
        this.onSpeedChange = onSpeedChange;

        setLayout(new BorderLayout(10, 10));
        setBackground(BmsTheme.BG_APP);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top playback bar
        JPanel playback = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        playback.setBackground(BmsTheme.BG_CARD);
        playback.setBorder(BorderFactory.createTitledBorder("Simulation Playback (All Values Simulated)"));
        JButton btnStart = new JButton("Start Simulation");
        JButton btnPause = new JButton("Pause");
        JButton btnReset = new JButton("Stop / Reset");
        JComboBox<String> cmbSpeed = new JComboBox<>(new String[]{"1x (Real-time)", "30x", "60x (1 min/s)", "300x"});
        cmbSpeed.setSelectedIndex(2);

        btnStart.addActionListener(e -> onStart.run());
        btnPause.addActionListener(e -> onPause.run());
        btnReset.addActionListener(e -> onReset.run());
        cmbSpeed.addActionListener(e -> {
            int i = cmbSpeed.getSelectedIndex();
            onSpeedChange.accept(i == 0 ? 1.0 : (i == 1 ? 30.0 : (i == 2 ? 60.0 : 300.0)));
        });
        playback.add(btnStart);
        playback.add(btnPause);
        playback.add(btnReset);
        playback.add(new JLabel("Speed:"));
        playback.add(cmbSpeed);
        add(playback, BorderLayout.NORTH);

        // Center 2x2 grid of controls
        JPanel grid = new JPanel(new GridLayout(2, 2, 10, 10));
        grid.setBackground(BmsTheme.BG_APP);

        // 1. Environmental Inputs
        JPanel envBox = new JPanel(new GridLayout(0, 1, 4, 4));
        envBox.setBackground(BmsTheme.BG_CARD);
        envBox.setBorder(BorderFactory.createTitledBorder("Environmental Inputs"));
        envBox.add(new JLabel("Target Room (Occupancy):"));
        envBox.add(cmbRoom);
        envBox.add(chkRoomOccupied);
        envBox.add(new JLabel("Time of Day (0-24h):"));
        envBox.add(sldTimeOfDay);
        envBox.add(new JLabel("Outdoor Temp (°C):"));
        envBox.add(sldOutTemp);
        envBox.add(new JLabel("Outdoor Humidity (% RH):"));
        envBox.add(sldOutRh);

        cmbRoom.addActionListener(e -> syncRoomUi());
        chkRoomOccupied.addActionListener(e -> {
            String rName = (String) cmbRoom.getSelectedItem();
            if (rName != null && bms.getRooms().containsKey(rName)) {
                bms.getRooms().get(rName).occupied = chkRoomOccupied.isSelected();
                bms.stepSimulation(0.01);
            }
        });
        sldTimeOfDay.addChangeListener(e -> { bms.getPhysics().timeOfDayHours = sldTimeOfDay.getValue(); bms.stepSimulation(0.01); });
        sldOutTemp.addChangeListener(e -> { bms.getPhysics().outdoorTempC = sldOutTemp.getValue(); });
        sldOutRh.addChangeListener(e -> { bms.getPhysics().outdoorRhPct = sldOutRh.getValue(); });

        // 2. Electrical Supply Inputs
        JPanel elecBox = new JPanel(new GridLayout(0, 1, 6, 6));
        elecBox.setBackground(BmsTheme.BG_CARD);
        elecBox.setBorder(BorderFactory.createTitledBorder("Electrical Supply Inputs"));
        elecBox.add(chkAcSupply);
        elecBox.add(chkDcSupply);
        elecBox.add(new JLabel("Building Power Alert Limit (W):"));
        elecBox.add(spnPowerLimit);

        chkAcSupply.addActionListener(e -> { bms.getRules().acSupplyAvailable = chkAcSupply.isSelected(); bms.stepSimulation(0.01); });
        chkDcSupply.addActionListener(e -> { bms.getRules().dcSupplyAvailable = chkDcSupply.isSelected(); bms.stepSimulation(0.01); });
        spnPowerLimit.addChangeListener(e -> { bms.getRules().buildingPowerLimitW = ((Number) spnPowerLimit.getValue()).doubleValue(); bms.stepSimulation(0.01); });

        // 3. Automation Rules
        JPanel ruleBox = new JPanel(new GridLayout(0, 1, 6, 6));
        ruleBox.setBackground(BmsTheme.BG_CARD);
        ruleBox.setBorder(BorderFactory.createTitledBorder("Automation Rules"));
        ruleBox.add(chkRuleOccLight);
        ruleBox.add(chkRuleUnoccOff);
        ruleBox.add(chkRuleTempHvac);
        ruleBox.add(chkRuleLowLux);

        chkRuleOccLight.addActionListener(e -> bms.getRules().ruleOccLightOn = chkRuleOccLight.isSelected());
        chkRuleUnoccOff.addActionListener(e -> bms.getRules().ruleUnoccLightOffDelay = chkRuleUnoccOff.isSelected());
        chkRuleTempHvac.addActionListener(e -> bms.getRules().ruleTempActivatesHvac = chkRuleTempHvac.isSelected());
        chkRuleLowLux.addActionListener(e -> bms.getRules().ruleLowLuxActivatesLight = chkRuleLowLux.isSelected());

        // 4. Manual Device Overrides
        JPanel devBox = new JPanel(new GridLayout(0, 1, 4, 4));
        devBox.setBackground(BmsTheme.BG_CARD);
        devBox.setBorder(BorderFactory.createTitledBorder("Manual Device Override"));
        devBox.add(cmbDevice);
        devBox.add(chkDevOverride);
        devBox.add(chkDevOn);
        devBox.add(chkDevOffline);
        devBox.add(new JLabel("Dimming / Output Level (%):"));
        devBox.add(sldDim);

        JButton btnApplyDev = new JButton("Apply Device Override");
        btnApplyDev.addActionListener(e -> applyDeviceOverride());
        devBox.add(btnApplyDev);

        grid.add(envBox);
        grid.add(elecBox);
        grid.add(ruleBox);
        grid.add(devBox);
        add(new JScrollPane(grid), BorderLayout.CENTER);
        refreshLists();
    }

    public void refreshLists() {
        String curRoom = (String) cmbRoom.getSelectedItem();
        cmbRoom.removeAllItems();
        for (String r : bms.getRooms().keySet()) cmbRoom.addItem(r);
        if (curRoom != null) cmbRoom.setSelectedItem(curRoom);
        syncRoomUi();

        String curDev = (String) cmbDevice.getSelectedItem();
        cmbDevice.removeAllItems();
        for (DeviceMetadata d : bms.getDevices()) {
            cmbDevice.addItem(d.deviceId + " | " + d.deviceName);
        }
        if (curDev != null) cmbDevice.setSelectedItem(curDev);
    }

    private void syncRoomUi() {
        String rName = (String) cmbRoom.getSelectedItem();
        if (rName != null && bms.getRooms().containsKey(rName)) {
            chkRoomOccupied.setSelected(bms.getRooms().get(rName).occupied);
        }
    }

    private void applyDeviceOverride() {
        String sel = (String) cmbDevice.getSelectedItem();
        if (sel == null) return;
        String id = sel.split(" \\| ")[0];
        for (DeviceMetadata d : bms.getDevices()) {
            if (d.deviceId.equals(id)) {
                d.manualOverride = chkDevOverride.isSelected();
                d.controlMode = d.manualOverride ? "MANUAL" : "AUTO";
                d.operatingState = chkDevOn.isSelected();
                d.dimLevelPct = sldDim.getValue();
                d.currentStatus = chkDevOffline.isSelected() ? DeviceStatus.OFFLINE : DeviceStatus.ONLINE;
                break;
            }
        }
        bms.stepSimulation(0.01);
    }
}
