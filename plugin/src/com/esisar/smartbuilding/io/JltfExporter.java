package com.esisar.smartbuilding.io;

import com.esisar.smartbuilding.bms.AlertRecord;
import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceCategory;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.sim.HomeModelExtractor;
import com.esisar.smartbuilding.sim.RoomEnvironmentState;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/**
 * Exports the active Smart Building Sweet Home 3D project and BMS state
 * to a structured JSON file with the .jltf extension.
 */
public final class JltfExporter {
    private JltfExporter() { }

    public static void exportWithDialog(Component parent, BmsDataService bms) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Export Project as .jltf");
        fc.setFileFilter(new FileNameExtensionFilter("Smart Building JLTF (*.jltf)", "jltf"));

        Home home = bms.getHome();
        String baseName = (home != null && home.getName() != null && !home.getName().trim().isEmpty())
            ? new File(home.getName()).getName().replaceAll("\\.sh3d$", "")
            : "SmartBuildingProject";
        fc.setSelectedFile(new File(baseName + ".jltf"));

        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = fc.getSelectedFile();
        if (!target.getName().toLowerCase(Locale.ROOT).endsWith(".jltf")) {
            target = new File(target.getParentFile(), target.getName() + ".jltf");
        }
        try {
            exportToFile(bms, target);
            JOptionPane.showMessageDialog(parent,
                "Project exported to:\n" + target.getAbsolutePath(),
                "Export .jltf Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(parent,
                "Failed to export .jltf file:\n" + ex.getMessage(),
                "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void exportToFile(BmsDataService bms, File file) throws IOException {
        String json = buildJson(bms);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            bw.write(json);
        }
    }

    public static String buildJson(BmsDataService bms) {
        Home home = bms.getHome();
        Map<String, RoomEnvironmentState> rooms = bms.getRooms();
        List<DeviceMetadata> devices = bms.getDevices();
        List<AlertRecord> alerts = bms.getAlertManager().getActiveAlerts();

        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));
        String nowIso = iso.format(new Date());

        String projName = (home != null && home.getName() != null) ? home.getName() : "Untitled";
        float wallH = home != null ? home.getWallHeight() : 250f;
        float ceilingH = HomeModelExtractor.getCeilingHeightCm(home);

        double totalAreaM2 = 0.0;
        for (RoomEnvironmentState r : rooms.values()) {
            totalAreaM2 += r.areaM2;
        }

        StringBuilder sb = new StringBuilder(4096);
        sb.append("{\n");
        sb.append("  \"format\": \"JLTF\",\n");
        sb.append("  \"version\": \"1.0\",\n");

        // project
        sb.append("  \"project\": {\n");
        sb.append("    \"name\": ").append(q(projName)).append(",\n");
        sb.append("    \"exportedAt\": ").append(q(nowIso)).append(",\n");
        sb.append("    \"unitLength\": \"cm\",\n");
        sb.append("    \"wallHeightCm\": ").append(fmt(wallH)).append(",\n");
        sb.append("    \"ceilingHeightCm\": ").append(fmt(ceilingH)).append("\n");
        sb.append("  },\n");

        // buildingSummary
        sb.append("  \"buildingSummary\": {\n");
        sb.append("    \"totalRooms\": ").append(rooms.size()).append(",\n");
        sb.append("    \"totalAreaM2\": ").append(fmt(totalAreaM2)).append(",\n");
        sb.append("    \"totalDevices\": ").append(devices.size()).append(",\n");
        sb.append("    \"acPowerW\": ").append(fmt(bms.getTotalAcPowerW())).append(",\n");
        sb.append("    \"dcPowerW\": ").append(fmt(bms.getTotalDcPowerW())).append(",\n");
        sb.append("    \"totalPowerW\": ").append(fmt(bms.getTotalPowerW())).append(",\n");
        sb.append("    \"acEnergyKwh\": ").append(fmt5(bms.getTotalAcEnergyKwh())).append(",\n");
        sb.append("    \"dcEnergyKwh\": ").append(fmt5(bms.getTotalDcEnergyKwh())).append(",\n");
        sb.append("    \"conversionLossKwh\": ").append(fmt5(bms.getConversionLossKwh())).append(",\n");
        sb.append("    \"systemStatus\": ").append(q(bms.getSystemStatus().name())).append("\n");
        sb.append("  },\n");

        // environment
        sb.append("  \"environment\": {\n");
        sb.append("    \"simTimeSec\": ").append(fmt(bms.getPhysics().simulationTimeSec)).append(",\n");
        sb.append("    \"timeOfDayHours\": ").append(fmt(bms.getPhysics().timeOfDayHours)).append(",\n");
        sb.append("    \"outdoorTempC\": ").append(fmt(bms.getPhysics().outdoorTempC)).append(",\n");
        sb.append("    \"outdoorRhPct\": ").append(fmt(bms.getPhysics().outdoorRhPct)).append(",\n");
        sb.append("    \"outdoorLux\": ").append(fmt(bms.getPhysics().getEffectiveOutdoorLux())).append("\n");
        sb.append("  },\n");

        // rooms
        sb.append("  \"rooms\": [\n");
        int rIdx = 0;
        for (RoomEnvironmentState r : rooms.values()) {
            if (rIdx++ > 0) sb.append(",\n");
            float[][] poly = findRoomPolygon(home, r.roomName);
            sb.append("    {\n");
            sb.append("      \"name\": ").append(q(r.roomName)).append(",\n");
            sb.append("      \"areaM2\": ").append(fmt(r.areaM2)).append(",\n");
            sb.append("      \"volumeM3\": ").append(fmt(r.volumeM3)).append(",\n");
            sb.append("      \"exteriorWallAreaM2\": ").append(fmt(r.exteriorWallAreaM2)).append(",\n");
            sb.append("      \"centerCm\": [").append(fmt(r.centerXCm)).append(", ").append(fmt(r.centerYCm)).append("],\n");
            sb.append("      \"polygonCm\": ").append(formatPolygon(poly)).append(",\n");
            sb.append("      \"indoorTempC\": ").append(fmt(r.indoorTempC)).append(",\n");
            sb.append("      \"indoorRhPct\": ").append(fmt(r.indoorRhPct)).append(",\n");
            sb.append("      \"indoorLux\": ").append(fmt(r.indoorLux)).append(",\n");
            sb.append("      \"occupied\": ").append(r.occupied).append(",\n");
            sb.append("      \"hvacOn\": ").append(r.hvacOn).append(",\n");
            sb.append("      \"lightingPowerW\": ").append(fmt(r.lightingPowerW)).append(",\n");
            sb.append("      \"hvacPowerW\": ").append(fmt(r.hvacPowerW)).append(",\n");
            sb.append("      \"appliancePowerW\": ").append(fmt(r.appliancePowerW)).append(",\n");
            sb.append("      \"windows\": [");
            for (int wi = 0; wi < r.windows.size(); wi++) {
                RoomEnvironmentState.WindowState w = r.windows.get(wi);
                if (wi > 0) sb.append(", ");
                sb.append("{\"name\": ").append(q(w.name))
                  .append(", \"areaM2\": ").append(fmt(w.areaM2))
                  .append(", \"orientation\": ").append(q(w.orientation))
                  .append(", \"open\": ").append(w.open)
                  .append(", \"blindsClosed\": ").append(w.blindsClosed)
                  .append("}");
            }
            sb.append("],\n");
            sb.append("      \"lights\": [");
            for (int li = 0; li < r.lights.size(); li++) {
                RoomEnvironmentState.LightState l = r.lights.get(li);
                if (li > 0) sb.append(", ");
                sb.append("{\"name\": ").append(q(l.name))
                  .append(", \"on\": ").append(l.on)
                  .append(", \"ratedPowerW\": ").append(fmt(l.ratedPowerW))
                  .append("}");
            }
            sb.append("]\n");
            sb.append("    }");
        }
        sb.append("\n  ],\n");

        // walls
        sb.append("  \"walls\": [\n");
        if (home != null) {
            int wIdx = 0;
            for (Wall w : home.getWalls()) {
                if (wIdx++ > 0) sb.append(",\n");
                double wh = w.getHeight() != null ? w.getHeight() : home.getWallHeight();
                sb.append("    {\"xStart\": ").append(fmt(w.getXStart()))
                  .append(", \"yStart\": ").append(fmt(w.getYStart()))
                  .append(", \"xEnd\": ").append(fmt(w.getXEnd()))
                  .append(", \"yEnd\": ").append(fmt(w.getYEnd()))
                  .append(", \"thicknessCm\": ").append(fmt(w.getThickness()))
                  .append(", \"heightCm\": ").append(fmt(wh))
                  .append(", \"lengthM\": ").append(fmt(w.getLength() / 100.0))
                  .append("}");
            }
        }
        sb.append("\n  ],\n");

        // devices
        sb.append("  \"devices\": [\n");
        for (int i = 0; i < devices.size(); i++) {
            DeviceMetadata d = devices.get(i);
            if (i > 0) sb.append(",\n");
            String cid = (d.pieceRef != null && d.pieceRef.getCatalogId() != null) ? d.pieceRef.getCatalogId() : "";
            float angle = d.pieceRef != null ? d.pieceRef.getAngle() : 0f;
            float wCm = d.pieceRef != null ? d.pieceRef.getWidth() : 0f;
            float dCm = d.pieceRef != null ? d.pieceRef.getDepth() : 0f;
            float hCm = d.pieceRef != null ? d.pieceRef.getHeight() : 0f;

            sb.append("    {\n");
            sb.append("      \"deviceId\": ").append(q(d.deviceId)).append(",\n");
            sb.append("      \"name\": ").append(q(d.deviceName)).append(",\n");
            sb.append("      \"catalogId\": ").append(q(cid)).append(",\n");
            sb.append("      \"category\": ").append(q(d.deviceCategory.name())).append(",\n");
            sb.append("      \"powerType\": ").append(q(d.powerType.name())).append(",\n");
            sb.append("      \"voltageV\": ").append(fmt(d.operatingVoltageV)).append(",\n");
            sb.append("      \"ratedPowerW\": ").append(d.ratedPowerW != null ? fmt(d.ratedPowerW) : "null").append(",\n");
            sb.append("      \"currentPowerW\": ").append(fmt(d.currentPowerW)).append(",\n");
            sb.append("      \"energyKwh\": ").append(fmt5(d.energyConsumptionKwh)).append(",\n");
            sb.append("      \"protocol\": ").append(q(d.protocol)).append(",\n");
            sb.append("      \"room\": ").append(q(d.roomLocation)).append(",\n");
            sb.append("      \"positionCm\": [").append(fmt(d.xCm)).append(", ").append(fmt(d.yCm)).append(", ").append(fmt(d.zCm)).append("],\n");
            sb.append("      \"angleRad\": ").append(fmt(angle)).append(",\n");
            sb.append("      \"dimensionsCm\": [").append(fmt(wCm)).append(", ").append(fmt(dCm)).append(", ").append(fmt(hCm)).append("],\n");
            sb.append("      \"status\": ").append(q(d.currentStatus.name())).append(",\n");
            sb.append("      \"operatingState\": ").append(d.operatingState).append(",\n");
            sb.append("      \"dimLevelPct\": ").append(d.dimLevelPct).append(",\n");
            sb.append("      \"controlMode\": ").append(q(d.controlMode));
            if (d.deviceCategory == DeviceCategory.SENSOR && d.sensorType != null) {
                sb.append(",\n");
                sb.append("      \"sensorType\": ").append(q(d.sensorType.name())).append(",\n");
                sb.append("      \"reading\": ").append(d.readingAvailable ? fmt(d.currentReading) : "null").append(",\n");
                sb.append("      \"unit\": ").append(q(d.measurementUnit)).append(",\n");
                sb.append("      \"minThreshold\": ").append(fmt(d.minThreshold)).append(",\n");
                sb.append("      \"maxThreshold\": ").append(fmt(d.maxThreshold)).append("\n");
            } else {
                sb.append("\n");
            }
            sb.append("    }");
        }
        sb.append("\n  ],\n");

        // alerts
        sb.append("  \"alerts\": [\n");
        for (int i = 0; i < alerts.size(); i++) {
            AlertRecord a = alerts.get(i);
            if (i > 0) sb.append(",\n");
            sb.append("    {\"id\": ").append(a.id)
              .append(", \"severity\": ").append(q(a.severity.name()))
              .append(", \"source\": ").append(q(a.sourceName))
              .append(", \"description\": ").append(q(a.description))
              .append(", \"value\": ").append(q(a.currentValue))
              .append(", \"threshold\": ").append(q(a.thresholdValue))
              .append(", \"acknowledged\": ").append(a.acknowledged)
              .append(", \"resolved\": ").append(a.resolved)
              .append("}");
        }
        sb.append("\n  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static float[][] findRoomPolygon(Home home, String roomName) {
        if (home == null || roomName == null) return null;
        for (Room r : home.getRooms()) {
            String n = r.getName() != null ? r.getName().trim() : "";
            if (roomName.equals(n)) {
                return r.getPoints();
            }
        }
        return null;
    }

    private static String formatPolygon(float[][] pts) {
        if (pts == null || pts.length == 0) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < pts.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append("[").append(fmt(pts[i][0])).append(", ").append(fmt(pts[i][1])).append("]");
        }
        sb.append("]");
        return sb.toString();
    }

    private static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0.0";
        return String.format(Locale.US, "%.2f", v);
    }

    private static String fmt5(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0.0";
        return String.format(Locale.US, "%.5f", v);
    }

    private static String q(String s) {
        if (s == null) return "null";
        StringBuilder out = new StringBuilder(s.length() + 4);
        out.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\b': out.append("\\b"); break;
                case '\f': out.append("\\f"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format(Locale.US, "\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        out.append('"');
        return out.toString();
    }
}
