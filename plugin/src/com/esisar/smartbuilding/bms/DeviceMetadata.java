package com.esisar.smartbuilding.bms;

import com.esisar.smartbuilding.sim.SensorType;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;

/**
 * Central metadata and runtime state for any smart sensor, actuator, or appliance
 * linked to a Sweet Home 3D HomePieceOfFurniture instance.
 */
public class DeviceMetadata {
    public final String deviceId;
    public String deviceName;
    public DeviceCategory deviceCategory;
    public PowerType powerType;
    public double operatingVoltageV;
    public Double ratedPowerW; // Nullable: null means "Not configured"
    public String protocol;
    public String roomLocation;
    public DeviceStatus currentStatus = DeviceStatus.ONLINE;
    public double currentPowerW = 0.0;
    public double energyConsumptionKwh = 0.0;
    public double lastUpdatedSec = 0.0;

    // Spatial coordinates (cm)
    public float xCm;
    public float yCm;
    public float zCm;

    // Sensor-specific fields
    public SensorType sensorType; // null for non-sensors
    public double currentReading = 0.0;
    public String measurementUnit = "";
    public double minThreshold = 0.0;
    public double maxThreshold = 100.0;
    public double minObserved = Double.POSITIVE_INFINITY;
    public double maxObserved = Double.NEGATIVE_INFINITY;
    public boolean readingAvailable = true;

    // Actuator / Appliance fields
    public String actuatorType = "";
    public boolean operatingState = true; // ON / OFF
    public int dimLevelPct = 100;         // 0..100%
    public String controlMode = "AUTO";   // AUTO / MANUAL
    public boolean manualOverride = false;

    // Transient link to Sweet Home 3D furniture piece
    public transient HomePieceOfFurniture pieceRef;

    public DeviceMetadata(String deviceId, String deviceName, DeviceCategory category,
                          PowerType powerType, double voltageV, Double ratedPowerW,
                          String protocol, String roomLocation) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.deviceCategory = category;
        this.powerType = powerType;
        this.operatingVoltageV = voltageV;
        this.ratedPowerW = ratedPowerW;
        this.protocol = protocol;
        this.roomLocation = roomLocation;
    }

    public boolean isPowerConfigured() {
        return ratedPowerW != null && ratedPowerW >= 0.0;
    }

    public String getRatedPowerDisplay() {
        return isPowerConfigured() ? String.format("%.1f W", ratedPowerW) : "Not configured";
    }

    public void recordReading(double val, double simTimeSec) {
        this.currentReading = val;
        this.lastUpdatedSec = simTimeSec;
        if (val < minObserved) minObserved = val;
        if (val > maxObserved) maxObserved = val;
    }
}
