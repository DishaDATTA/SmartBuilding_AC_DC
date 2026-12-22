package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceCategory;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.bms.DeviceStatus;
import com.esisar.smartbuilding.sim.RoomEnvironmentState;
import com.esisar.smartbuilding.sim.SensorType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Locale;

/**
 * Floating inspector popup opened when clicking a sensor, actuator, or appliance in the 3D view.
 * Displays live values and provides immediate Turn ON/OFF, dimming, online/offline, and occupancy controls.
 */
public class DeviceQuickPopupDialog extends JDialog implements BmsDataService.BmsListener {
    private final BmsDataService bms;
    private DeviceMetadata device;

    private final JLabel lblTitle = new JLabel("", SwingConstants.LEFT);
    private final JLabel lblStatusBadge = new JLabel("ONLINE", SwingConstants.CENTER);
    private final JLabel lblPrimaryValue = new JLabel("--", SwingConstants.CENTER);
    private final JLabel lblMeta = new JLabel("", SwingConstants.LEFT);

    private final JToggleButton btnPowerToggle = new JToggleButton("Turn ON / OFF");
    private final JCheckBox chkManualOverride = new JCheckBox("Manual Override");
    private final JCheckBox chkOffline = new JCheckBox("Offline (Disconnected)");
    private final JCheckBox chkRoomOccupied = new JCheckBox("Room Occupied");
    private final JSlider sldDim = new JSlider(0, 100, 100);
    private final JLabel lblDimVal = new JLabel("100 %");

    private boolean updatingUi = false;

    public DeviceQuickPopupDialog(Window owner, BmsDataService bms, DeviceMetadata device,
                                  Point screenLocation, Runnable onOpenDashboard) {
        super(owner, "3D Device Inspector", ModalityType.MODELESS);
        this.bms = bms;
        this.device = device;

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(BmsTheme.BG_APP);

        // Header
        JPanel header = new JPanel(new BorderLayout(8, 4));
        header.setBackground(new Color(0x0F, 0x17, 0x2A));
        header.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        lblStatusBadge.setOpaque(true);
        lblStatusBadge.setForeground(Color.WHITE);
        lblStatusBadge.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        lblStatusBadge.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        header.add(lblTitle, BorderLayout.CENTER);
        header.add(lblStatusBadge, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Center: Live Reading / Power + Metadata
        JPanel center = new JPanel(new BorderLayout(6, 6));
        center.setBackground(BmsTheme.BG_APP);
        center.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        JPanel valueCard = new JPanel(new BorderLayout(4, 4));
        valueCard.setBackground(BmsTheme.BG_CARD);
        valueCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BmsTheme.BORDER_CARD),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        lblPrimaryValue.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        lblPrimaryValue.setForeground(BmsTheme.TEXT_PRIMARY);
        lblMeta.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        lblMeta.setForeground(BmsTheme.TEXT_MUTED);
        valueCard.add(lblPrimaryValue, BorderLayout.NORTH);
        valueCard.add(lblMeta, BorderLayout.CENTER);
        center.add(valueCard, BorderLayout.NORTH);

        // Controls card
        JPanel controls = new JPanel(new GridLayout(0, 1, 4, 4));
        controls.setBackground(BmsTheme.BG_CARD);
        controls.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Quick Controls"),
            BorderFactory.createEmptyBorder(4, 8, 6, 8)
        ));

        btnPowerToggle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        btnPowerToggle.addActionListener(e -> {
            if (updatingUi) return;
            boolean nextOn = btnPowerToggle.isSelected();
            chkManualOverride.setSelected(true);
            bms.applyQuickDeviceControl(this.device, nextOn, sldDim.getValue(), true, chkOffline.isSelected());
        });

        chkManualOverride.setBackground(BmsTheme.BG_CARD);
        chkManualOverride.addActionListener(e -> {
            if (updatingUi) return;
            bms.applyQuickDeviceControl(this.device, btnPowerToggle.isSelected(), sldDim.getValue(),
                chkManualOverride.isSelected(), chkOffline.isSelected());
        });

        chkOffline.setBackground(BmsTheme.BG_CARD);
        chkOffline.addActionListener(e -> {
            if (updatingUi) return;
            bms.applyQuickDeviceControl(this.device, btnPowerToggle.isSelected(), sldDim.getValue(),
                chkManualOverride.isSelected(), chkOffline.isSelected());
        });

        chkRoomOccupied.setBackground(BmsTheme.BG_CARD);
        chkRoomOccupied.addActionListener(e -> {
            if (updatingUi) return;
            RoomEnvironmentState room = bms.getRooms().get(this.device.roomLocation);
            if (room != null) {
                room.occupied = chkRoomOccupied.isSelected();
                bms.stepSimulation(0.01);
            }
        });

        JPanel dimRow = new JPanel(new BorderLayout(6, 0));
        dimRow.setBackground(BmsTheme.BG_CARD);
        sldDim.setBackground(BmsTheme.BG_CARD);
        sldDim.addChangeListener(e -> {
            lblDimVal.setText(sldDim.getValue() + " %");
            if (updatingUi || sldDim.getValueIsAdjusting()) return;
            chkManualOverride.setSelected(true);
            bms.applyQuickDeviceControl(this.device, btnPowerToggle.isSelected(), sldDim.getValue(),
                true, chkOffline.isSelected());
        });
        dimRow.add(new JLabel("Level:"), BorderLayout.WEST);
        dimRow.add(sldDim, BorderLayout.CENTER);
        dimRow.add(lblDimVal, BorderLayout.EAST);

        if (device.deviceCategory != DeviceCategory.SENSOR) {
            controls.add(btnPowerToggle);
            controls.add(dimRow);
            controls.add(chkManualOverride);
        } else {
            controls.add(chkRoomOccupied);
        }
        controls.add(chkOffline);

        center.add(controls, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // Footer buttons
        JPanel footer = new JPanel(new BorderLayout(6, 0));
        footer.setBackground(BmsTheme.BG_APP);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        if (onOpenDashboard != null) {
            JButton btnDash = new JButton("Open BMS Dashboard");
            btnDash.addActionListener(e -> onOpenDashboard.run());
            footer.add(btnDash, BorderLayout.WEST);
        }
        JButton btnClose = new JButton("Close");
        btnClose.addActionListener(e -> dispose());
        footer.add(btnClose, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        bms.addListener(this);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                bms.removeListener(DeviceQuickPopupDialog.this);
            }
        });

        refreshUi();
        pack();
        setSize(Math.max(330, getWidth()), getHeight());
        positionNear(screenLocation);
    }

    public void setTargetDevice(DeviceMetadata newDevice, Point screenLocation) {
        this.device = newDevice;
        refreshUi();
        if (screenLocation != null) {
            positionNear(screenLocation);
        }
    }

    private void positionNear(Point p) {
        if (p == null) {
            setLocationRelativeTo(getOwner());
            return;
        }
        Rectangle screen = Toolkit.getDefaultToolkit().getScreenSize() != null
            ? new Rectangle(Toolkit.getDefaultToolkit().getScreenSize())
            : new Rectangle(0, 0, 1920, 1080);
        int x = Math.min(p.x + 14, screen.width - getWidth() - 20);
        int y = Math.min(p.y + 14, screen.height - getHeight() - 40);
        setLocation(Math.max(10, x), Math.max(10, y));
    }

    @Override
    public void onBmsUpdated() {
        SwingUtilities.invokeLater(() -> {
            if (!isDisplayable()) return;
            // Re-resolve device metadata in case syncWithHome rebuilt the list
            if (device.pieceRef != null) {
                DeviceMetadata latest = bms.findDeviceForPiece(device.pieceRef);
                if (latest != null) this.device = latest;
            }
            refreshUi();
        });
    }

    private void refreshUi() {
        if (device == null) return;
        updatingUi = true;
        try {
            lblTitle.setText("<html>" + device.deviceName + "<br><small>"
                + device.deviceId + " &bull; " + device.roomLocation + "</small></html>");

            lblStatusBadge.setText(device.currentStatus.getLabel().toUpperCase());
            if (device.currentStatus == DeviceStatus.OFFLINE) {
                lblStatusBadge.setBackground(BmsTheme.STATUS_OFFLINE);
            } else if (device.currentStatus == DeviceStatus.WARNING) {
                lblStatusBadge.setBackground(BmsTheme.STATUS_WARNING);
            } else {
                lblStatusBadge.setBackground(BmsTheme.STATUS_GREEN);
            }

            if (device.deviceCategory == DeviceCategory.SENSOR && device.sensorType != null) {
                if (!device.readingAvailable || device.currentStatus == DeviceStatus.OFFLINE) {
                    lblPrimaryValue.setText("Unavailable");
                } else if (device.sensorType == SensorType.OCCUPANCY) {
                    lblPrimaryValue.setText(device.currentReading >= 0.5 ? "OCCUPIED" : "UNOCCUPIED");
                } else {
                    lblPrimaryValue.setText(String.format(Locale.US, "%.2f %s",
                        device.currentReading, device.measurementUnit));
                }
                String minMax = (device.minObserved < Double.POSITIVE_INFINITY)
                    ? String.format(Locale.US, "%.1f / %.1f", device.minObserved, device.maxObserved)
                    : "--";
                lblMeta.setText(String.format(Locale.US,
                    "<html>Supply: <b>%s %.0f V</b> (%s) &bull; %s<br>"
                        + "Min/Max: %s &bull; Thresholds: %.1f .. %.1f %s<br>"
                        + "Pos (m): X=%.2f, Y=%.2f, Z=%.2f</html>",
                    device.powerType.getLabel(), device.operatingVoltageV, device.getRatedPowerDisplay(),
                    device.protocol, minMax, device.minThreshold, device.maxThreshold, device.measurementUnit,
                    device.xCm / 100f, device.yCm / 100f, device.zCm / 100f));
            } else {
                String stateWord = device.operatingState ? "ON" : "OFF";
                lblPrimaryValue.setText(String.format(Locale.US, "%s  •  %.1f W", stateWord, device.currentPowerW));
                lblMeta.setText(String.format(Locale.US,
                    "<html>Supply: <b>%s %.0f V</b> &bull; Rated: %s &bull; Energy: <b>%.4f kWh</b><br>"
                        + "Protocol: %s &bull; Mode: %s (%d%%)<br>"
                        + "Pos (m): X=%.2f, Y=%.2f, Z=%.2f</html>",
                    device.powerType.getLabel(), device.operatingVoltageV, device.getRatedPowerDisplay(),
                    device.energyConsumptionKwh, device.protocol, device.controlMode, device.dimLevelPct,
                    device.xCm / 100f, device.yCm / 100f, device.zCm / 100f));
            }

            btnPowerToggle.setSelected(device.operatingState);
            btnPowerToggle.setText(device.operatingState ? "ON  —  Click to Turn OFF" : "OFF  —  Click to Turn ON");
            btnPowerToggle.setBackground(device.operatingState ? new Color(0xDC, 0xFC, 0xE7) : new Color(0xFE, 0xE2, 0xE2));
            chkManualOverride.setSelected(device.manualOverride);
            chkOffline.setSelected(device.currentStatus == DeviceStatus.OFFLINE);
            sldDim.setValue(device.dimLevelPct);
            lblDimVal.setText(device.dimLevelPct + " %");

            RoomEnvironmentState room = bms.getRooms().get(device.roomLocation);
            chkRoomOccupied.setSelected(room != null && room.occupied);
        } finally {
            updatingUi = false;
        }
    }
}
