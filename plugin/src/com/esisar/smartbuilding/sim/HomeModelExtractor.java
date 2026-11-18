package com.esisar.smartbuilding.sim;

import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.DoorOrWindow;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Light;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Extracts room geometry, windows, lights, and appliances from a Sweet Home 3D Home
 * and manages virtual sensor placement & 3D marker synchronization.
 */
public class HomeModelExtractor {
    public static final String SENSOR_PREFIX = "[SENSOR:";

    public static Map<String, RoomEnvironmentState> extractRooms(Home home) {
        Map<String, RoomEnvironmentState> map = new LinkedHashMap<>();
        double wallHeightM = home.getWallHeight() / 100.0;

        int unnamedIdx = 1;
        for (Room room : home.getRooms()) {
            String name = (room.getName() != null && !room.getName().trim().isEmpty())
                ? room.getName().trim()
                : "Room " + unnamedIdx++;
            double areaM2 = room.getArea() / 10000.0;
            double volumeM3 = areaM2 * wallHeightM;

            float[][] pts = room.getPoints();
            float cx = 0f, cy = 0f;
            double perimeterM = 0.0;
            if (pts != null && pts.length > 0) {
                for (int i = 0; i < pts.length; i++) {
                    cx += pts[i][0];
                    cy += pts[i][1];
                    float[] next = pts[(i + 1) % pts.length];
                    double dx = (next[0] - pts[i][0]) / 100.0;
                    double dy = (next[1] - pts[i][1]) / 100.0;
                    perimeterM += Math.sqrt(dx * dx + dy * dy);
                }
                cx /= pts.length;
                cy /= pts.length;
            }
            // Approximate exterior wall area as ~45% of perimeter * wallHeight
            double extWallArea = perimeterM * 0.45 * wallHeightM;
            map.put(name, new RoomEnvironmentState(name, areaM2, volumeM3, extWallArea, cx, cy));
        }

        if (map.isEmpty()) {
            map.put("Default Room", new RoomEnvironmentState("Default Room", 20.0, 50.0, 18.0, 250f, 250f));
        }

        // Associate windows, lights, and appliances to rooms
        for (HomePieceOfFurniture piece : home.getFurniture()) {
            if (piece.getName() != null && piece.getName().startsWith(SENSOR_PREFIX)) {
                continue;
            }
            RoomEnvironmentState targetRoom = findContainingRoom(home, map, piece.getX(), piece.getY());
            if (targetRoom == null) {
                continue;
            }

            String pName = piece.getName() != null ? piece.getName() : "Item";
            if (piece instanceof HomeDoorOrWindow || piece.isDoorOrWindow()) {
                if (pName.toLowerCase().contains("window")) {
                    double winAreaM2 = (piece.getWidth() / 100.0) * (piece.getHeight() / 100.0) * 0.75;
                    String orient = inferOrientation(pName, piece.getAngle());
                    targetRoom.windows.add(new RoomEnvironmentState.WindowState(
                        pName, piece.getX(), piece.getY(), Math.max(0.4, winAreaM2), orient));
                }
            } else if (piece instanceof HomeLight) {
                targetRoom.lights.add(new RoomEnvironmentState.LightState(pName, 12.0));
            } else {
                double powerW = inferAppliancePower(pName);
                if (powerW > 0.0) {
                    boolean defaultOn = pName.toLowerCase().contains("fridge");
                    targetRoom.appliances.add(new RoomEnvironmentState.ApplianceState(pName, powerW, defaultOn));
                }
            }
        }
        return map;
    }

    public static List<VirtualSensor> createDefaultSensors(Map<String, RoomEnvironmentState> rooms) {
        List<VirtualSensor> sensors = new ArrayList<>();
        int idx = 1;
        for (RoomEnvironmentState r : rooms.values()) {
            sensors.add(new VirtualSensor(String.format("S-LUX-%02d", idx), SensorType.LUX, r.roomName, r.centerXCm, r.centerYCm, 85f, 1.0));
            sensors.add(new VirtualSensor(String.format("S-TMP-%02d", idx), SensorType.TEMPERATURE, r.roomName, r.centerXCm, r.centerYCm, 120f, 1.0));
            sensors.add(new VirtualSensor(String.format("S-HUM-%02d", idx), SensorType.HUMIDITY, r.roomName, r.centerXCm, r.centerYCm, 120f, 1.0));
            sensors.add(new VirtualSensor(String.format("S-OCC-%02d", idx), SensorType.OCCUPANCY, r.roomName, r.centerXCm, r.centerYCm, 220f, 1.0));
            sensors.add(new VirtualSensor(String.format("S-PWR-%02d", idx), SensorType.POWER, r.roomName, r.centerXCm, r.centerYCm, 150f, 1.0));
            idx++;
        }
        return sensors;
    }

    /**
     * Places a small visible 3D marker in Sweet Home 3D for a virtual sensor.
     */
    public static void placeSensorMarkerInHome(Home home, UserPreferences preferences, VirtualSensor sensor) {
        String markerName = SENSOR_PREFIX + sensor.getType().name() + "] " + sensor.getId();
        for (HomePieceOfFurniture p : home.getFurniture()) {
            if (markerName.equals(p.getName())) {
                return;
            }
        }
        CatalogPieceOfFurniture template = findAnySmallBox(preferences);
        if (template == null) return;
        HomePieceOfFurniture marker = new HomePieceOfFurniture(template);
        marker.setName(markerName);
        marker.setWidth(18f);
        marker.setDepth(18f);
        marker.setHeight(18f);
        marker.setX(sensor.getXCm());
        marker.setY(sensor.getYCm());
        marker.setElevation(sensor.getZCm());
        marker.setColor(colorForType(sensor.getType()));
        home.addPieceOfFurniture(marker);
    }

    private static Integer colorForType(SensorType type) {
        switch (type) {
            case LUX: return 0xFFD54F;
            case TEMPERATURE: return 0xEF5350;
            case HUMIDITY: return 0x42A5F5;
            case OCCUPANCY: return 0x66BB6A;
            case POWER: return 0xAB47BC;
            default: return 0x90A4AE;
        }
    }

    private static CatalogPieceOfFurniture findAnySmallBox(UserPreferences prefs) {
        if (prefs == null) return null;
        for (FurnitureCategory cat : prefs.getFurnitureCatalog().getCategories()) {
            for (CatalogPieceOfFurniture p : cat.getFurniture()) {
                if (!(p instanceof DoorOrWindow) && !(p instanceof Light)) {
                    return p;
                }
            }
        }
        return null;
    }

    private static RoomEnvironmentState findContainingRoom(Home home, Map<String, RoomEnvironmentState> map, float x, float y) {
        for (Room room : home.getRooms()) {
            if (room.containsPoint(x, y, 25f)) {
                String name = room.getName() != null ? room.getName().trim() : "";
                if (map.containsKey(name)) return map.get(name);
            }
        }
        // Fallback: nearest room center
        RoomEnvironmentState best = null;
        double bestDist = Double.MAX_VALUE;
        for (RoomEnvironmentState r : map.values()) {
            double d = Math.hypot(x - r.centerXCm, y - r.centerYCm);
            if (d < bestDist) {
                bestDist = d;
                best = r;
            }
        }
        return best;
    }

    private static String inferOrientation(String name, float angleRad) {
        String lower = name.toLowerCase();
        if (lower.contains("_s")) return "S";
        if (lower.contains("_n")) return "N";
        if (lower.contains("_e")) return "E";
        if (lower.contains("_w")) return "W";
        double deg = Math.toDegrees(angleRad) % 360.0;
        if (deg < 0) deg += 360.0;
        if (deg < 45 || deg >= 315) return "S";
        if (deg < 135) return "E";
        if (deg < 225) return "N";
        return "W";
    }

    private static double inferAppliancePower(String name) {
        String lower = name.toLowerCase();
        if (lower.contains("fridge")) return 120.0;
        if (lower.contains("tv")) return 95.0;
        if (lower.contains("pc") || lower.contains("desk") || lower.contains("computer")) return 150.0;
        if (lower.contains("oven") || lower.contains("cook")) return 1800.0;
        if (lower.contains("wash")) return 500.0;
        return 0.0;
    }
}
