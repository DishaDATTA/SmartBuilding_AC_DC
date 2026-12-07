package com.esisar.smartbuilding.bms;

public enum DeviceStatus {
    ONLINE("Online"),
    OFFLINE("Offline"),
    WARNING("Warning");

    private final String label;
    DeviceStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
