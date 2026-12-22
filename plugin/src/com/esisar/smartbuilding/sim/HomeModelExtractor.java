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
 * Extracts room geometry, windows, lights, appliances, and catalog-placed
 * Smart Sensors / Smart Actuators from ANY Sweet Home 3D Home model.
 */
public class HomeModelExtractor {
    public static final String SENSOR_PREFIX = "[SENSOR:";

    public static SensorType detectSensorType(HomePieceOfFurniture piece) {
        String cid = piece.getCatalogId() != null ? piece.getCatalogId().toLowerCase() : "";
        String name = piece.getName() != null ? piece.getName().toLowerCase() : "";

        if (cid.equals("esisar#sensor_lux") || name.contains("light sensor") || name.contains("[sensor:lux]")) {
            return SensorType.LUX;
        }
        if (cid.equals("esisar#sensor_temp") || name.contains("temperature sensor") || name.contains("[sensor:temperature]")) {
            return SensorType.TEMPERATURE;
        }
        if (cid.equals("esisar#sensor_hum") || name.contains("humidity sensor") || name.contains("[sensor:humidity]")) {
            return SensorType.HUMIDITY;
        }
        if (cid.equals("esisar#sensor_occ") || name.contains("occupancy") || name.contains("pir sensor") || name.contains("[sensor:occupancy]")) {
            return SensorType.OCCUPANCY;
        }
        if (cid.equals("esisar#sensor_pwr") || name.contains("power meter") || name.contains("[sensor:power]")) {
            return SensorType.POWER;
        }
        return null;
    }

    public static boolean isSmartCeilingLight(HomePieceOfFurniture piece) {
        String cid = piece.getCatalogId() != null ? piece.getCatalogId().toLowerCase() : "";
        String name = piece.getName() != null ? piece.getName().toLowerCase() : "";
        return cid.startsWith("esisar#act_led")
            || name.contains("smart led");
    }

    public static boolean isSmartActuator(HomePieceOfFurniture piece) {
        String cid = piece.getCatalogId() != null ? piece.getCatalogId().toLowerCase() : "";
        String name = piece.getName() != null ? piece.getName().toLowerCase() : "";
        return cid.startsWith("esisar#act_")
            || name.contains("smart led")
            || name.contains("smart hvac")
            || name.contains("motorized blind")
            || name.contains("smart plug")
            || name.contains("spe + podl");
    }

    /**
     * Returns the ceiling height (cm) for the selected level or home wall height.
     */
    public static float getCeilingHeightCm(Home home) {
        if (home == null) return 250f;
        if (home.getSelectedLevel() != null && home.getSelectedLevel().getHeight() > 0f) {
            return home.getSelectedLevel().getHeight();
        }
        for (com.eteks.sweethome3d.model.Wall w : home.getWalls()) {
            if (w.getHeight() != null && w.getHeight() > 0f) {
                return w.getHeight();
            }
        }
        return home.getWallHeight() > 0f ? home.getWallHeight() : 250f;
    }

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
            double extWallArea = perimeterM * 0.45 * wallHeightM;
            map.put(name, new RoomEnvironmentState(name, areaM2, volumeM3, extWallArea, cx, cy));
        }

        if (map.isEmpty()) {
            map.put("Default Space", new RoomEnvironmentState("Default Space", 20.0, 50.0, 18.0, 250f, 250f));
        }

        // Associate windows, lights, appliances, and catalog actuators with rooms
        for (HomePieceOfFurniture piece : home.getFurniture()) {
            if (detectSensorType(piece) != null) {
                continue;
            }
            RoomEnvironmentState targetRoom = findContainingRoom(home, map, piece.getX(), piece.getY());
            if (targetRoom == null) {
                continue;
            }

            String pName = piece.getName() != null ? piece.getName() : "Item";
            String lower = pName.toLowerCase();
            String cid = piece.getCatalogId() != null ? piece.getCatalogId().toLowerCase() : "";

            if (piece instanceof HomeDoorOrWindow || piece.isDoorOrWindow()) {
                if (lower.contains("window")) {
                    double winAreaM2 = (piece.getWidth() / 100.0) * (piece.getHeight() / 100.0) * 0.75;
                    String orient = inferOrientation(pName, piece.getAngle());
                    targetRoom.windows.add(new RoomEnvironmentState.WindowState(
                        pName, piece.getX(), piece.getY(), Math.max(0.4, winAreaM2), orient));
                }
            } else if (piece instanceof HomeLight || cid.startsWith("esisar#act_led") || lower.contains("smart led")) {
                targetRoom.lights.add(new RoomEnvironmentState.LightState(pName, 12.0));
            } else if (cid.equals("esisar#act_hvac") || lower.contains("smart hvac")) {
                targetRoom.hvacOn = true;
            } else if (cid.equals("esisar#act_plug") || lower.contains("smart plug")) {
                targetRoom.appliances.add(new RoomEnvironmentState.ApplianceState(pName, 100.0, true));
            } else if (cid.equals("esisar#act_spe") || lower.contains("spe + podl")) {
                targetRoom.appliances.add(new RoomEnvironmentState.ApplianceState(pName, 5.0, true));
            } else {
                double powerW = inferAppliancePower(pName);
                if (powerW > 0.0) {
                    boolean defaultOn = lower.contains("fridge");
                    targetRoom.appliances.add(new RoomEnvironmentState.ApplianceState(pName, powerW, defaultOn));
                }
            }
        }
        return map;
    }

    /**
     * Scans the active Home for all sensors dragged from the Smart Sensors catalog.
     */
    public static List<VirtualSensor> extractPlacedSensors(Home home, Map<String, RoomEnvironmentState> rooms) {
        List<VirtualSensor> sensors = new ArrayList<>();
        Map<SensorType, Integer> counts = new LinkedHashMap<>();
        for (HomePieceOfFurniture piece : home.getFurniture()) {
            SensorType type = detectSensorType(piece);
            if (type == null) continue;

            int n = counts.getOrDefault(type, 0) + 1;
            counts.put(type, n);
            RoomEnvironmentState room = findContainingRoom(home, rooms, piece.getX(), piece.getY());
            String roomName = room != null ? room.roomName : rooms.keySet().iterator().next();
            String id = String.format("S-%s-%02d", type.name().substring(0, 3), n);
            sensors.add(new VirtualSensor(id, type, roomName, piece.getX(), piece.getY(), piece.getElevation(), 1.0));
        }
        return sensors;
    }

    /**
     * Places a catalog sensor piece (or fallback marker) into the Sweet Home 3D Home.
     */
    public static void placeSensorInHome(Home home, UserPreferences preferences, SensorType type, float x, float y, float z) {
        CatalogPieceOfFurniture template = findCatalogSensorTemplate(preferences, type);
        if (template != null) {
            HomePieceOfFurniture piece = new HomePieceOfFurniture(template);
            piece.setX(x);
            piece.setY(y);
            piece.setElevation(z);
            home.addPieceOfFurniture(piece);
            return;
        }
        // Fallback if .sh3f library isn't loaded
        CatalogPieceOfFurniture box = findAnySmallBox(preferences);
        if (box == null) return;
        HomePieceOfFurniture marker = new HomePieceOfFurniture(box);
        marker.setName(SENSOR_PREFIX + type.name() + "]");
        marker.setWidth(14f);
        marker.setDepth(14f);
        marker.setHeight(14f);
        marker.setX(x);
        marker.setY(y);
        marker.setElevation(z);
        home.addPieceOfFurniture(marker);
    }

    private static CatalogPieceOfFurniture findCatalogSensorTemplate(UserPreferences prefs, SensorType type) {
        if (prefs == null) return null;
        String targetId;
        switch (type) {
            case LUX: targetId = "esisar#sensor_lux"; break;
            case TEMPERATURE: targetId = "esisar#sensor_temp"; break;
            case HUMIDITY: targetId = "esisar#sensor_hum"; break;
            case OCCUPANCY: targetId = "esisar#sensor_occ"; break;
            default: targetId = "esisar#sensor_pwr"; break;
        }
        for (FurnitureCategory cat : prefs.getFurnitureCatalog().getCategories()) {
            for (CatalogPieceOfFurniture p : cat.getFurniture()) {
                if (targetId.equalsIgnoreCase(p.getId())) {
                    return p;
                }
            }
        }
        return null;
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

    public static RoomEnvironmentState findContainingRoom(Home home, Map<String, RoomEnvironmentState> map, float x, float y) {
        for (Room room : home.getRooms()) {
            if (room.containsPoint(x, y, 25f)) {
                String name = room.getName() != null ? room.getName().trim() : "";
                if (map.containsKey(name)) return map.get(name);
            }
        }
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
