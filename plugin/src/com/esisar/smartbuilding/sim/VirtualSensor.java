package com.esisar.smartbuilding.sim;

/**
 * Represents a virtual sensor placed inside a Sweet Home 3D room.
 * Coordinates are stored in Sweet Home 3D centimeters (cm).
 */
public class VirtualSensor {
    private final String id;
    private final SensorType type;
    private String roomName;
    private float xCm;
    private float yCm;
    private float zCm;
    private double currentValue;
    private double timestampSec;
    private double updateIntervalSec;

    public VirtualSensor(String id, SensorType type, String roomName,
                         float xCm, float yCm, float zCm, double updateIntervalSec) {
        this.id = id;
        this.type = type;
        this.roomName = roomName;
        this.xCm = xCm;
        this.yCm = yCm;
        this.zCm = zCm;
        this.updateIntervalSec = updateIntervalSec;
        this.currentValue = 0.0;
        this.timestampSec = 0.0;
    }

    public String getId() { return id; }
    public SensorType getType() { return type; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public float getXCm() { return xCm; }
    public float getYCm() { return yCm; }
    public float getZCm() { return zCm; }
    public void setPositionCm(float xCm, float yCm, float zCm) {
        this.xCm = xCm;
        this.yCm = yCm;
        this.zCm = zCm;
    }
    public double getCurrentValue() { return currentValue; }
    public void setCurrentValue(double currentValue) { this.currentValue = currentValue; }
    public String getUnit() { return type.getUnit(); }
    public double getTimestampSec() { return timestampSec; }
    public void setTimestampSec(double timestampSec) { this.timestampSec = timestampSec; }
    public double getUpdateIntervalSec() { return updateIntervalSec; }
    public void setUpdateIntervalSec(double updateIntervalSec) { this.updateIntervalSec = updateIntervalSec; }
}
