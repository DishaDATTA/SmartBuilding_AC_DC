package com.esisar.smartbuilding.bms;

public enum DeviceCategory {
    SENSOR("Sensor"),
    ACTUATOR("Actuator"),
    APPLIANCE("Appliance");

    private final String label;
    DeviceCategory(String label) { this.label = label; }
    public String getLabel() { return label; }
}
