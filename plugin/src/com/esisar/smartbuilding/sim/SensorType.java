package com.esisar.smartbuilding.sim;

/**
 * Supported virtual sensor types in the Smart Building simulation.
 */
public enum SensorType {
    LUX("Light Intensity", "lux"),
    TEMPERATURE("Temperature", "°C"),
    HUMIDITY("Relative Humidity", "% RH"),
    OCCUPANCY("Occupancy", "bool"),
    POWER("Electrical Power", "W");

    private final String label;
    private final String unit;

    SensorType(String label, String unit) {
        this.label = label;
        this.unit = unit;
    }

    public String getLabel() {
        return label;
    }

    public String getUnit() {
        return unit;
    }
}
