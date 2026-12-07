package com.esisar.smartbuilding.bms;

/**
 * Configurable BMS automation rules linking sensors, actuators, and AC/DC supplies.
 */
public class AutomationRuleEngine {
    public boolean ruleOccLightOn = true;
    public boolean ruleUnoccLightOffDelay = true;
    public double unoccDelaySec = 30.0;
    public boolean ruleTempActivatesHvac = true;
    public double tempHvacThresholdC = 24.0;
    public boolean ruleLowLuxActivatesLight = true;
    public double lowLuxThreshold = 300.0;

    public boolean acSupplyAvailable = true;
    public boolean dcSupplyAvailable = true;
    public double buildingPowerLimitW = 3500.0;

    // Tracks how long each room has been unoccupied
    private final java.util.Map<String, Double> unoccTimersSec = new java.util.HashMap<>();

    public void resetTimers() {
        unoccTimersSec.clear();
    }

    /**
     * Evaluates automation rules for a room and updates its non-overridden actuators.
     */
    public void applyRulesForRoom(String roomName, boolean occupied, double roomTempC,
                                  double roomLux, double dtSec,
                                  java.util.List<DeviceMetadata> roomDevices) {
        if (occupied) {
            unoccTimersSec.put(roomName, 0.0);
        } else {
            double prev = unoccTimersSec.getOrDefault(roomName, 0.0);
            unoccTimersSec.put(roomName, prev + dtSec);
        }
        double unoccDuration = unoccTimersSec.getOrDefault(roomName, 0.0);

        for (DeviceMetadata dev : roomDevices) {
            if (dev.deviceCategory != DeviceCategory.ACTUATOR || dev.manualOverride) {
                continue;
            }
            String lower = dev.deviceName.toLowerCase();
            if (lower.contains("led") || lower.contains("light")) {
                if (ruleOccLightOn && occupied && (!ruleLowLuxActivatesLight || roomLux < lowLuxThreshold)) {
                    dev.operatingState = true;
                } else if (ruleLowLuxActivatesLight && occupied && roomLux < lowLuxThreshold) {
                    dev.operatingState = true;
                } else if (ruleUnoccLightOffDelay && !occupied && unoccDuration >= unoccDelaySec) {
                    dev.operatingState = false;
                }
            } else if (lower.contains("hvac")) {
                if (ruleTempActivatesHvac) {
                    if (roomTempC > tempHvacThresholdC) {
                        dev.operatingState = true;
                    } else if (roomTempC < tempHvacThresholdC - 1.5) {
                        dev.operatingState = false;
                    }
                }
            }
        }
    }
}
