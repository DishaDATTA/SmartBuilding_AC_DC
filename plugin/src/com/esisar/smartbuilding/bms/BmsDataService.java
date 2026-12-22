package com.esisar.smartbuilding.bms;

import com.esisar.smartbuilding.sim.BuildingPhysicsEngine;
import com.esisar.smartbuilding.sim.HomeModelExtractor;
import com.esisar.smartbuilding.sim.RoomEnvironmentState;
import com.esisar.smartbuilding.sim.SensorType;
import com.eteks.sweethome3d.model.CollectionEvent;
import com.eteks.sweethome3d.model.CollectionListener;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

/**
 * Central BMS data service: single source of truth for Overview, Energy,
 * Environmental, Device Monitoring, Alerts, and Simulation Controls.
 */
public class BmsDataService {
    public enum SystemStatus {
        NORMAL("Normal"),
        WARNING("Warning"),
        CRITICAL("Critical");

        private final String label;
        SystemStatus(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public static class HistoryPoint {
        public final double simTimeMin;
        public final double acPowerW;
        public final double dcPowerW;
        public final double totalPowerW;
        public final double avgTempC;
        public final double avgRhPct;
        public final double avgLux;
        public final boolean anyOccupied;

        public HistoryPoint(double simTimeMin, double acPowerW, double dcPowerW,
                            double totalPowerW, double avgTempC, double avgRhPct,
                            double avgLux, boolean anyOccupied) {
            this.simTimeMin = simTimeMin;
            this.acPowerW = acPowerW;
            this.dcPowerW = dcPowerW;
            this.totalPowerW = totalPowerW;
            this.avgTempC = avgTempC;
            this.avgRhPct = avgRhPct;
            this.avgLux = avgLux;
            this.anyOccupied = anyOccupied;
        }
    }

    public interface BmsListener {
        void onBmsUpdated();
    }

    private final Home home;
    private final BuildingPhysicsEngine physics = new BuildingPhysicsEngine();
    private final AlertManager alertManager = new AlertManager();
    private final AutomationRuleEngine rules = new AutomationRuleEngine();
    private final List<BmsListener> listeners = new ArrayList<>();
    private final List<HistoryPoint> history = new ArrayList<>();
    private static final int MAX_HISTORY = 300;

    private Map<String, RoomEnvironmentState> rooms = new LinkedHashMap<>();
    private final List<DeviceMetadata> devices = new ArrayList<>();
    private final Properties persistedProps = new Properties();
    private final File configFile;

    // Aggregate KPIs
    private double totalAcPowerW = 0.0;
    private double totalDcPowerW = 0.0;
    private double totalAcEnergyKwh = 0.0;
    private double totalDcEnergyKwh = 0.0;
    private double conversionLossKwh = 0.0;

    private final Map<HomePieceOfFurniture, PropertyChangeListener> pieceListeners = new IdentityHashMap<>();
    private final Map<Room, PropertyChangeListener> roomListeners = new IdentityHashMap<>();
    private final Map<Wall, PropertyChangeListener> wallListeners = new IdentityHashMap<>();
    private CollectionListener<HomePieceOfFurniture> furnitureListener;
    private CollectionListener<Room> roomsListener;
    private CollectionListener<Wall> wallsListener;
    private boolean syncing = false;

    public BmsDataService(Home home) {
        this.home = home;
        File appDir = new File(System.getenv("APPDATA") != null
            ? System.getenv("APPDATA") + "\\eTeks\\Sweet Home 3D"
            : System.getProperty("user.home"));
        if (!appDir.exists()) appDir.mkdirs();
        this.configFile = new File(appDir, "bms_device_config.properties");
        loadPersistedProps();

        if (home != null) {
            furnitureListener = new CollectionListener<HomePieceOfFurniture>() {
                @Override
                public void collectionChanged(CollectionEvent<HomePieceOfFurniture> ev) {
                    if (ev.getType() == CollectionEvent.Type.ADD && ev.getItem() != null) {
                        snapCeilingLightIfNeeded(ev.getItem());
                        attachPieceListener(ev.getItem());
                    } else if (ev.getType() == CollectionEvent.Type.DELETE && ev.getItem() != null) {
                        detachPieceListener(ev.getItem());
                    }
                    syncWithHome();
                }
            };
            roomsListener = new CollectionListener<Room>() {
                @Override
                public void collectionChanged(CollectionEvent<Room> ev) {
                    if (ev.getType() == CollectionEvent.Type.ADD && ev.getItem() != null) {
                        attachRoomListener(ev.getItem());
                    } else if (ev.getType() == CollectionEvent.Type.DELETE && ev.getItem() != null) {
                        detachRoomListener(ev.getItem());
                    }
                    syncWithHome();
                }
            };
            wallsListener = new CollectionListener<Wall>() {
                @Override
                public void collectionChanged(CollectionEvent<Wall> ev) {
                    if (ev.getType() == CollectionEvent.Type.ADD && ev.getItem() != null) {
                        attachWallListener(ev.getItem());
                    } else if (ev.getType() == CollectionEvent.Type.DELETE && ev.getItem() != null) {
                        detachWallListener(ev.getItem());
                    }
                    syncWithHome();
                }
            };
            home.addFurnitureListener(furnitureListener);
            home.addRoomsListener(roomsListener);
            home.addWallsListener(wallsListener);
            for (HomePieceOfFurniture p : home.getFurniture()) attachPieceListener(p);
            for (Room r : home.getRooms()) attachRoomListener(r);
            for (Wall w : home.getWalls()) attachWallListener(w);
            syncWithHome();
        }
    }

    private void snapCeilingLightIfNeeded(HomePieceOfFurniture piece) {
        if (!HomeModelExtractor.isSmartCeilingLight(piece)) return;
        float ceilingH = HomeModelExtractor.getCeilingHeightCm(home);
        float targetElev = Math.max(0f, ceilingH - piece.getHeight());
        if (Math.abs(piece.getElevation() - targetElev) > 0.5f) {
            boolean prevSync = syncing;
            syncing = true;
            try {
                piece.setElevation(targetElev);
            } finally {
                syncing = prevSync;
            }
        }
    }

    private void attachPieceListener(HomePieceOfFurniture piece) {
        if (pieceListeners.containsKey(piece)) return;
        PropertyChangeListener pcl = new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                if (syncing) return;
                String pn = evt.getPropertyName();
                if ("X".equals(pn) || "Y".equals(pn) || "ELEVATION".equals(pn)
                        || "NAME".equals(pn) || "WIDTH".equals(pn) || "DEPTH".equals(pn)
                        || "HEIGHT".equals(pn) || "ANGLE".equals(pn) || "LEVEL".equals(pn)) {
                    syncWithHome();
                }
            }
        };
        piece.addPropertyChangeListener(pcl);
        pieceListeners.put(piece, pcl);
    }

    private void detachPieceListener(HomePieceOfFurniture piece) {
        PropertyChangeListener pcl = pieceListeners.remove(piece);
        if (pcl != null) piece.removePropertyChangeListener(pcl);
    }

    private void attachRoomListener(Room room) {
        if (roomListeners.containsKey(room)) return;
        PropertyChangeListener pcl = evt -> {
            if (!syncing) syncWithHome();
        };
        room.addPropertyChangeListener(pcl);
        roomListeners.put(room, pcl);
    }

    private void detachRoomListener(Room room) {
        PropertyChangeListener pcl = roomListeners.remove(room);
        if (pcl != null) room.removePropertyChangeListener(pcl);
    }

    private void attachWallListener(Wall wall) {
        if (wallListeners.containsKey(wall)) return;
        PropertyChangeListener pcl = evt -> {
            if (!syncing) syncWithHome();
        };
        wall.addPropertyChangeListener(pcl);
        wallListeners.put(wall, pcl);
    }

    private void detachWallListener(Wall wall) {
        PropertyChangeListener pcl = wallListeners.remove(wall);
        if (pcl != null) wall.removePropertyChangeListener(pcl);
    }

    public synchronized void dispose() {
        if (home != null) {
            if (furnitureListener != null) home.removeFurnitureListener(furnitureListener);
            if (roomsListener != null) home.removeRoomsListener(roomsListener);
            if (wallsListener != null) home.removeWallsListener(wallsListener);
        }
        for (Map.Entry<HomePieceOfFurniture, PropertyChangeListener> e : pieceListeners.entrySet()) {
            e.getKey().removePropertyChangeListener(e.getValue());
        }
        pieceListeners.clear();
        for (Map.Entry<Room, PropertyChangeListener> e : roomListeners.entrySet()) {
            e.getKey().removePropertyChangeListener(e.getValue());
        }
        roomListeners.clear();
        for (Map.Entry<Wall, PropertyChangeListener> e : wallListeners.entrySet()) {
            e.getKey().removePropertyChangeListener(e.getValue());
        }
        wallListeners.clear();
        listeners.clear();
    }

    public void addListener(BmsListener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    public void removeListener(BmsListener l) {
        listeners.remove(l);
    }

    private void notifyListeners() {
        for (BmsListener l : listeners) {
            l.onBmsUpdated();
        }
    }

    private void loadPersistedProps() {
        if (configFile.exists()) {
            try (FileInputStream fis = new FileInputStream(configFile)) {
                persistedProps.load(fis);
            } catch (Exception ignored) { }
        }
    }

    public void saveDeviceConfig(DeviceMetadata d) {
        String prefix = configKey(d.deviceId);
        if (d.ratedPowerW != null) {
            persistedProps.setProperty(prefix + ".ratedPowerW", String.valueOf(d.ratedPowerW));
        }
        persistedProps.setProperty(prefix + ".powerType", d.powerType.name());
        persistedProps.setProperty(prefix + ".voltageV", String.valueOf(d.operatingVoltageV));
        persistedProps.setProperty(prefix + ".protocol", d.protocol);
        persistedProps.setProperty(prefix + ".minThresh", String.valueOf(d.minThreshold));
        persistedProps.setProperty(prefix + ".maxThresh", String.valueOf(d.maxThreshold));
        try (FileOutputStream fos = new FileOutputStream(configFile)) {
            persistedProps.store(fos, "Smart Building BMS Device Metadata");
        } catch (Exception ignored) { }
        recomputeAggregates();
        notifyListeners();
    }

    private String configKey(String deviceId) {
        String hName = (home != null && home.getName() != null) ? home.getName().replaceAll("[^a-zA-Z0-9]", "_") : "default";
        return hName + "." + deviceId;
    }

    public synchronized void syncWithHome() {
        if (home == null) return;
        syncing = true;
        try {
            Map<String, RoomEnvironmentState> prevRooms = this.rooms;
            this.rooms = HomeModelExtractor.extractRooms(home);
            // Preserve live room environmental state across geometry/sensor edits
            for (Map.Entry<String, RoomEnvironmentState> entry : this.rooms.entrySet()) {
                RoomEnvironmentState oldR = prevRooms.get(entry.getKey());
                if (oldR != null) {
                    RoomEnvironmentState newR = entry.getValue();
                    newR.indoorTempC = oldR.indoorTempC;
                    newR.indoorRhPct = oldR.indoorRhPct;
                    newR.indoorLux = oldR.indoorLux;
                    newR.occupied = oldR.occupied;
                    newR.autoLightingEnabled = oldR.autoLightingEnabled;
                    newR.luxThreshold = oldR.luxThreshold;
                    newR.hvacOn = oldR.hvacOn;
                    newR.hvacSetpointC = oldR.hvacSetpointC;
                    newR.cumulativeEnergyKwh = oldR.cumulativeEnergyKwh;
                }
            }

            // Preserve existing energy & overrides by piece reference first, then deviceId
            Map<HomePieceOfFurniture, DeviceMetadata> prevByPiece = new IdentityHashMap<>();
            Map<String, DeviceMetadata> prevById = new LinkedHashMap<>();
            for (DeviceMetadata d : devices) {
                if (d.pieceRef != null) prevByPiece.put(d.pieceRef, d);
                prevById.put(d.deviceId, d);
            }
            devices.clear();

            int idx = 1;
            for (HomePieceOfFurniture piece : home.getFurniture()) {
                if (piece instanceof HomeDoorOrWindow || piece.isDoorOrWindow()) {
                    continue;
                }
                SensorType st = HomeModelExtractor.detectSensorType(piece);
                RoomEnvironmentState room = HomeModelExtractor.findContainingRoom(home, rooms, piece.getX(), piece.getY());
                String roomName = room != null ? room.roomName : "Unassigned";
                String pName = piece.getName() != null ? piece.getName() : "Device " + idx;

                DeviceMetadata d = createMetadataForPiece(piece, st, pName, roomName, idx++);
                if (d == null) continue;

                DeviceMetadata prev = prevByPiece.get(piece);
                if (prev == null) prev = prevById.get(d.deviceId);
                if (prev != null) {
                    d.energyConsumptionKwh = prev.energyConsumptionKwh;
                    d.operatingState = prev.operatingState;
                    d.dimLevelPct = prev.dimLevelPct;
                    d.manualOverride = prev.manualOverride;
                    d.controlMode = prev.controlMode;
                    d.minObserved = prev.minObserved;
                    d.maxObserved = prev.maxObserved;
                    d.currentStatus = prev.currentStatus;
                }
                applyPersistedOverrides(d);
                devices.add(d);
            }
            updateReadingsFromRooms();
            recomputeAggregates();
            notifyListeners();
        } finally {
            syncing = false;
        }
    }

    public synchronized DeviceMetadata findDeviceForPiece(HomePieceOfFurniture piece) {
        if (piece == null) return null;
        for (DeviceMetadata d : devices) {
            if (d.pieceRef == piece) return d;
        }
        return null;
    }

    public synchronized void applyQuickDeviceControl(DeviceMetadata d, boolean operatingState, int dimLevelPct,
                                                     boolean manualOverride, boolean offline) {
        if (d == null) return;
        d.operatingState = operatingState;
        d.dimLevelPct = Math.max(0, Math.min(100, dimLevelPct));
        d.manualOverride = manualOverride;
        d.controlMode = manualOverride ? "MANUAL" : "AUTO";
        d.currentStatus = offline ? DeviceStatus.OFFLINE : DeviceStatus.ONLINE;
        if (d.pieceRef instanceof HomeLight) {
            boolean powered = !offline && isSupplyAvailable(d) && d.operatingState && d.dimLevelPct > 0;
            ((HomeLight) d.pieceRef).setPower(powered ? (d.dimLevelPct / 100.0f) : 0.0f);
        }
        stepSimulation(0.01);
    }

    private DeviceMetadata createMetadataForPiece(HomePieceOfFurniture piece, SensorType st,
                                                  String pName, String roomName, int seq) {
        String cid = piece.getCatalogId() != null ? piece.getCatalogId().toLowerCase() : "";
        String lower = pName.toLowerCase();

        if (st != null) {
            String id = String.format("SEN-%s-%02d", st.name().substring(0, 3), seq);
            DeviceMetadata d = new DeviceMetadata(id, pName, DeviceCategory.SENSOR, PowerType.DC, 24.0, 0.5, "1000BASE-T1 SPE / PoDL", roomName);
            d.sensorType = st;
            d.measurementUnit = st.getUnit();
            d.xCm = piece.getX(); d.yCm = piece.getY(); d.zCm = piece.getElevation();
            d.pieceRef = piece;
            switch (st) {
                case TEMPERATURE: d.minThreshold = 16.0; d.maxThreshold = 26.0; break;
                case HUMIDITY: d.minThreshold = 30.0; d.maxThreshold = 70.0; break;
                case LUX: d.minThreshold = 150.0; d.maxThreshold = 2000.0; break;
                case OCCUPANCY: d.minThreshold = 0.0; d.maxThreshold = 1.0; break;
                case POWER: d.minThreshold = 0.0; d.maxThreshold = 2500.0; break;
            }
            return d;
        }

        if (piece instanceof HomeLight || cid.startsWith("esisar#act_led") || lower.contains("led") || lower.contains("light")) {
            String id = String.format("ACT-LED-%02d", seq);
            DeviceMetadata d = new DeviceMetadata(id, pName, DeviceCategory.ACTUATOR, PowerType.DC, 48.0, 18.0, "PoDL / DALI-DC", roomName);
            d.actuatorType = "Lighting";
            d.xCm = piece.getX(); d.yCm = piece.getY(); d.zCm = piece.getElevation();
            d.pieceRef = piece;
            return d;
        }
        if (cid.equals("esisar#act_hvac") || lower.contains("hvac")) {
            String id = String.format("ACT-HVAC-%02d", seq);
            DeviceMetadata d = new DeviceMetadata(id, pName, DeviceCategory.ACTUATOR, PowerType.AC, 230.0, 850.0, "BACnet/IP", roomName);
            d.actuatorType = "HVAC";
            d.xCm = piece.getX(); d.yCm = piece.getY(); d.zCm = piece.getElevation();
            d.pieceRef = piece;
            return d;
        }
        if (cid.equals("esisar#act_blind") || lower.contains("blind")) {
            String id = String.format("ACT-BLD-%02d", seq);
            DeviceMetadata d = new DeviceMetadata(id, pName, DeviceCategory.ACTUATOR, PowerType.DC, 24.0, 15.0, "SPE / KNX", roomName);
            d.actuatorType = "Shading";
            d.operatingState = false;
            d.xCm = piece.getX(); d.yCm = piece.getY(); d.zCm = piece.getElevation();
            d.pieceRef = piece;
            return d;
        }
        if (cid.equals("esisar#act_plug") || lower.contains("plug")) {
            String id = String.format("ACT-PLG-%02d", seq);
            DeviceMetadata d = new DeviceMetadata(id, pName, DeviceCategory.ACTUATOR, PowerType.AC, 230.0, 25.0, "Wi-Fi / MQTT", roomName);
            d.actuatorType = "Smart Plug";
            d.xCm = piece.getX(); d.yCm = piece.getY(); d.zCm = piece.getElevation();
            d.pieceRef = piece;
            return d;
        }
        if (cid.equals("esisar#act_spe") || lower.contains("spe")) {
            String id = String.format("NET-SPE-%02d", seq);
            DeviceMetadata d = new DeviceMetadata(id, pName, DeviceCategory.ACTUATOR, PowerType.DC, 48.0, 5.0, "1000BASE-T1 SPE + PoDL", roomName);
            d.actuatorType = "SPE/PoDL Node";
            d.xCm = piece.getX(); d.yCm = piece.getY(); d.zCm = piece.getElevation();
            d.pieceRef = piece;
            return d;
        }

        // Known appliances in Sweet Home 3D
        Double appPower = null;
        if (lower.contains("fridge")) appPower = 120.0;
        else if (lower.contains("tv")) appPower = 95.0;
        else if (lower.contains("washer")) appPower = 500.0;
        else if (lower.contains("oven") || lower.contains("cook")) appPower = 1800.0;
        else if (lower.contains("pc") || lower.contains("desk") || lower.contains("computer")) appPower = 150.0;
        else if (lower.contains("hood")) appPower = 110.0;

        if (appPower != null || lower.contains("appliance")) {
            String id = String.format("APP-%02d", seq);
            DeviceMetadata d = new DeviceMetadata(id, pName, DeviceCategory.APPLIANCE, PowerType.AC, 230.0, appPower, "AC Mains", roomName);
            d.xCm = piece.getX(); d.yCm = piece.getY(); d.zCm = piece.getElevation();
            d.pieceRef = piece;
            return d;
        }
        return null; // Ignore passive furniture like beds, sofas, tables
    }

    private void applyPersistedOverrides(DeviceMetadata d) {
        String p = configKey(d.deviceId);
        if (persistedProps.containsKey(p + ".ratedPowerW")) {
            try { d.ratedPowerW = Double.parseDouble(persistedProps.getProperty(p + ".ratedPowerW")); } catch (Exception ignored) { }
        }
        if (persistedProps.containsKey(p + ".powerType")) {
            try { d.powerType = PowerType.valueOf(persistedProps.getProperty(p + ".powerType")); } catch (Exception ignored) { }
        }
        if (persistedProps.containsKey(p + ".voltageV")) {
            try { d.operatingVoltageV = Double.parseDouble(persistedProps.getProperty(p + ".voltageV")); } catch (Exception ignored) { }
        }
        if (persistedProps.containsKey(p + ".protocol")) {
            d.protocol = persistedProps.getProperty(p + ".protocol");
        }
        if (persistedProps.containsKey(p + ".minThresh")) {
            try { d.minThreshold = Double.parseDouble(persistedProps.getProperty(p + ".minThresh")); } catch (Exception ignored) { }
        }
        if (persistedProps.containsKey(p + ".maxThresh")) {
            try { d.maxThreshold = Double.parseDouble(persistedProps.getProperty(p + ".maxThresh")); } catch (Exception ignored) { }
        }
    }

    public synchronized void stepSimulation(double dtSec) {
        physics.simulationTimeSec += dtSec;

        // 1. Apply automation rules per room
        for (RoomEnvironmentState r : rooms.values()) {
            List<DeviceMetadata> roomDevs = getDevicesInRoom(r.roomName);
            rules.applyRulesForRoom(r.roomName, r.occupied, r.indoorTempC, r.indoorLux, dtSec, roomDevs);

            // Sync room actuator states to physics
            boolean anyLight = false;
            boolean anyHvac = false;
            for (DeviceMetadata d : roomDevs) {
                boolean powered = isSupplyAvailable(d);
                if (d.actuatorType.equals("Lighting") && d.operatingState && powered && d.dimLevelPct > 0) {
                    anyLight = true;
                    if (d.pieceRef instanceof HomeLight) {
                        ((HomeLight) d.pieceRef).setPower(d.dimLevelPct / 100.0f);
                    }
                } else if (d.pieceRef instanceof HomeLight) {
                    ((HomeLight) d.pieceRef).setPower(0.0f);
                }
                if (d.actuatorType.equals("HVAC") && d.operatingState && powered) {
                    anyHvac = true;
                }
                if (d.actuatorType.equals("Shading") && powered) {
                    r.setAllBlindsClosed(d.operatingState);
                }
            }
            r.autoLightingEnabled = false; // Controlled by BMS rules + devices
            r.setAllLightsOn(anyLight);
            r.hvacOn = anyHvac;
            physics.stepRoom(r, dtSec);
        }

        // 2. Update device power, energy, readings, and alerts
        double dtHours = dtSec / 3600.0;
        for (DeviceMetadata d : devices) {
            boolean supplyOk = isSupplyAvailable(d);
            if (d.currentStatus == DeviceStatus.OFFLINE) {
                d.currentPowerW = 0.0;
                alertManager.raise("OFFLINE:" + d.deviceId, physics.simulationTimeSec, d.deviceName,
                    "Device disconnected / offline", AlertRecord.Severity.WARNING, "Offline", "Online");
            } else {
                alertManager.resolve("OFFLINE:" + d.deviceId);
                if (!supplyOk) {
                    d.currentPowerW = 0.0;
                    d.currentStatus = DeviceStatus.WARNING;
                } else if (d.isPowerConfigured() && d.operatingState) {
                    d.currentPowerW = d.ratedPowerW * (d.dimLevelPct / 100.0);
                    d.energyConsumptionKwh += (d.currentPowerW * dtHours) / 1000.0;
                    d.currentStatus = DeviceStatus.ONLINE;
                } else {
                    d.currentPowerW = 0.0;
                    d.currentStatus = DeviceStatus.ONLINE;
                }
            }
        }

        updateReadingsFromRooms();
        recomputeAggregates();

        // Accumulate AC/DC energy & separate conversion loss estimate (~8% AC/DC adapter loss on AC loads)
        totalAcEnergyKwh += (totalAcPowerW * dtHours) / 1000.0;
        totalDcEnergyKwh += (totalDcPowerW * dtHours) / 1000.0;
        conversionLossKwh += ((totalAcPowerW * 0.08 + totalDcPowerW * 0.04) * dtHours) / 1000.0;

        evaluateSystemAlerts();
        recordHistoryPoint();
        notifyListeners();
    }

    private boolean isSupplyAvailable(DeviceMetadata d) {
        if (d.powerType == PowerType.AC) return rules.acSupplyAvailable;
        if (d.powerType == PowerType.DC) return rules.dcSupplyAvailable;
        return rules.acSupplyAvailable || rules.dcSupplyAvailable;
    }

    private void updateReadingsFromRooms() {
        for (DeviceMetadata d : devices) {
            if (d.deviceCategory != DeviceCategory.SENSOR || d.sensorType == null) continue;
            RoomEnvironmentState r = rooms.get(d.roomLocation);
            if (r == null || d.currentStatus == DeviceStatus.OFFLINE) {
                d.readingAvailable = false;
                continue;
            }
            d.readingAvailable = true;
            switch (d.sensorType) {
                case LUX:
                    d.recordReading(physics.computeSensorLux(r, d.xCm, d.yCm), physics.simulationTimeSec);
                    break;
                case TEMPERATURE:
                    d.recordReading(r.indoorTempC, physics.simulationTimeSec);
                    break;
                case HUMIDITY:
                    d.recordReading(r.indoorRhPct, physics.simulationTimeSec);
                    break;
                case OCCUPANCY:
                    d.recordReading(r.occupied ? 1.0 : 0.0, physics.simulationTimeSec);
                    break;
                case POWER:
                    double roomP = 0.0;
                    for (DeviceMetadata other : devices) {
                        if (d.roomLocation.equals(other.roomLocation) && other.deviceCategory != DeviceCategory.SENSOR) {
                            roomP += other.currentPowerW;
                        }
                    }
                    d.recordReading(roomP, physics.simulationTimeSec);
                    break;
            }
        }
    }

    private void evaluateSystemAlerts() {
        if (!rules.acSupplyAvailable) {
            alertManager.raise("SUPPLY:AC", physics.simulationTimeSec, "AC Distribution Bus",
                "AC supply failure — AC devices unpowered", AlertRecord.Severity.CRITICAL, "0 V", "230 V");
        } else {
            alertManager.resolve("SUPPLY:AC");
        }
        if (!rules.dcSupplyAvailable) {
            alertManager.raise("SUPPLY:DC", physics.simulationTimeSec, "DC Distribution Bus",
                "DC supply failure — DC devices unpowered", AlertRecord.Severity.CRITICAL, "0 V", "24/48 V");
        } else {
            alertManager.resolve("SUPPLY:DC");
        }

        double totalP = totalAcPowerW + totalDcPowerW;
        if (totalP > rules.buildingPowerLimitW) {
            alertManager.raise("POWER:LIMIT", physics.simulationTimeSec, "Building Main Meter",
                "Total power consumption exceeds configured limit", AlertRecord.Severity.CRITICAL,
                String.format("%.0f W", totalP), String.format("%.0f W", rules.buildingPowerLimitW));
        } else {
            alertManager.resolve("POWER:LIMIT");
        }

        for (DeviceMetadata d : devices) {
            if (d.deviceCategory != DeviceCategory.SENSOR || !d.readingAvailable || d.sensorType == null) continue;
            if (d.sensorType == SensorType.OCCUPANCY) {
                if (d.currentReading >= 0.5) {
                    alertManager.raise("OCC:" + d.deviceId, physics.simulationTimeSec, d.deviceName,
                        "Occupancy detected in " + d.roomLocation, AlertRecord.Severity.INFO, "Occupied", "Event");
                } else {
                    alertManager.resolve("OCC:" + d.deviceId);
                }
                continue;
            }
            if (d.currentReading > d.maxThreshold) {
                d.currentStatus = DeviceStatus.WARNING;
                alertManager.raise("HIGH:" + d.deviceId, physics.simulationTimeSec, d.deviceName,
                    d.sensorType.getLabel() + " above upper threshold in " + d.roomLocation,
                    AlertRecord.Severity.WARNING,
                    String.format("%.1f %s", d.currentReading, d.measurementUnit),
                    String.format("<= %.1f %s", d.maxThreshold, d.measurementUnit));
            } else if (d.currentReading < d.minThreshold) {
                d.currentStatus = DeviceStatus.WARNING;
                alertManager.raise("LOW:" + d.deviceId, physics.simulationTimeSec, d.deviceName,
                    d.sensorType.getLabel() + " below lower threshold in " + d.roomLocation,
                    AlertRecord.Severity.WARNING,
                    String.format("%.1f %s", d.currentReading, d.measurementUnit),
                    String.format(">= %.1f %s", d.minThreshold, d.measurementUnit));
            } else {
                alertManager.resolve("HIGH:" + d.deviceId);
                alertManager.resolve("LOW:" + d.deviceId);
                if (d.currentStatus == DeviceStatus.WARNING && isSupplyAvailable(d)) {
                    d.currentStatus = DeviceStatus.ONLINE;
                }
            }
        }
    }

    public synchronized void recomputeAggregates() {
        double acW = 0.0, dcW = 0.0;
        for (DeviceMetadata d : devices) {
            if (d.currentStatus == DeviceStatus.OFFLINE || !isSupplyAvailable(d) || !d.operatingState || !d.isPowerConfigured()) {
                d.currentPowerW = 0.0;
                continue;
            }
            d.currentPowerW = d.ratedPowerW * (d.dimLevelPct / 100.0);
            if (d.powerType == PowerType.AC) acW += d.currentPowerW;
            else if (d.powerType == PowerType.DC) dcW += d.currentPowerW;
            else { acW += d.currentPowerW * 0.5; dcW += d.currentPowerW * 0.5; }
        }
        this.totalAcPowerW = acW;
        this.totalDcPowerW = dcW;
    }

    private void recordHistoryPoint() {
        if (history.size() >= MAX_HISTORY) history.remove(0);
        history.add(new HistoryPoint(
            physics.simulationTimeSec / 60.0,
            totalAcPowerW, totalDcPowerW, totalAcPowerW + totalDcPowerW,
            getAvgTempC(), getAvgHumidityPct(), getAvgLux(), isAnyRoomOccupied()
        ));
    }

    public synchronized void resetSimulation() {
        physics.simulationTimeSec = 0.0;
        totalAcEnergyKwh = 0.0;
        totalDcEnergyKwh = 0.0;
        conversionLossKwh = 0.0;
        history.clear();
        alertManager.clearAllActive();
        rules.resetTimers();
        for (DeviceMetadata d : devices) {
            d.energyConsumptionKwh = 0.0;
            d.minObserved = Double.POSITIVE_INFINITY;
            d.maxObserved = Double.NEGATIVE_INFINITY;
            d.currentStatus = DeviceStatus.ONLINE;
        }
        updateReadingsFromRooms();
        recomputeAggregates();
        notifyListeners();
    }

    public List<DeviceMetadata> getDevicesInRoom(String roomName) {
        List<DeviceMetadata> out = new ArrayList<>();
        for (DeviceMetadata d : devices) {
            if (roomName.equals(d.roomLocation)) out.add(d);
        }
        return out;
    }

    // Getters for all 6 dashboard tabs
    public Home getHome() { return home; }
    public BuildingPhysicsEngine getPhysics() { return physics; }
    public AlertManager getAlertManager() { return alertManager; }
    public AutomationRuleEngine getRules() { return rules; }
    public Map<String, RoomEnvironmentState> getRooms() { return rooms; }
    public List<DeviceMetadata> getDevices() { return new ArrayList<>(devices); }
    public List<HistoryPoint> getHistory() { return new ArrayList<>(history); }

    public double getTotalAcPowerW() { return totalAcPowerW; }
    public double getTotalDcPowerW() { return totalDcPowerW; }
    public double getTotalPowerW() { return totalAcPowerW + totalDcPowerW; }
    public double getTotalAcEnergyKwh() { return totalAcEnergyKwh; }
    public double getTotalDcEnergyKwh() { return totalDcEnergyKwh; }
    public double getTotalEnergyKwh() { return totalAcEnergyKwh + totalDcEnergyKwh; }
    public double getConversionLossKwh() { return conversionLossKwh; }

    public double getAcPowerPct() {
        double tot = getTotalPowerW();
        return tot > 0 ? (totalAcPowerW / tot) * 100.0 : 0.0;
    }

    public double getDcPowerPct() {
        double tot = getTotalPowerW();
        return tot > 0 ? (totalDcPowerW / tot) * 100.0 : 0.0;
    }

    public double getAvgTempC() {
        if (rooms.isEmpty()) return 0.0;
        double sum = 0.0;
        for (RoomEnvironmentState r : rooms.values()) sum += r.indoorTempC;
        return sum / rooms.size();
    }

    public double getAvgHumidityPct() {
        if (rooms.isEmpty()) return 0.0;
        double sum = 0.0;
        for (RoomEnvironmentState r : rooms.values()) sum += r.indoorRhPct;
        return sum / rooms.size();
    }

    public double getAvgLux() {
        if (rooms.isEmpty()) return 0.0;
        double sum = 0.0;
        for (RoomEnvironmentState r : rooms.values()) sum += r.indoorLux;
        return sum / rooms.size();
    }

    public boolean isAnyRoomOccupied() {
        for (RoomEnvironmentState r : rooms.values()) {
            if (r.occupied) return true;
        }
        return false;
    }

    public SystemStatus getSystemStatus() {
        if (alertManager.countUnresolved(AlertRecord.Severity.CRITICAL) > 0) return SystemStatus.CRITICAL;
        if (alertManager.countUnresolved(AlertRecord.Severity.WARNING) > 0) return SystemStatus.WARNING;
        for (DeviceMetadata d : devices) {
            if (d.currentStatus == DeviceStatus.OFFLINE || d.currentStatus == DeviceStatus.WARNING) {
                return SystemStatus.WARNING;
            }
        }
        return SystemStatus.NORMAL;
    }
}
