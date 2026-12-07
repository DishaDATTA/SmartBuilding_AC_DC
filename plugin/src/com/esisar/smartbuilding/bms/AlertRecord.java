package com.esisar.smartbuilding.bms;

/**
 * Immutable/trackable BMS alert record with severity, acknowledgment, and resolution state.
 */
public class AlertRecord {
    public enum Severity {
        INFO("Information"),
        WARNING("Warning"),
        CRITICAL("Critical");

        private final String label;
        Severity(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public final long id;
    public final String alertKey;
    public final double simTimeSec;
    public final String timestampStr;
    public final String sourceName;
    public final String description;
    public final Severity severity;
    public final String currentValue;
    public final String thresholdValue;
    public boolean acknowledged = false;
    public boolean resolved = false;

    public AlertRecord(long id, String alertKey, double simTimeSec, String timestampStr,
                       String sourceName, String description, Severity severity,
                       String currentValue, String thresholdValue) {
        this.id = id;
        this.alertKey = alertKey;
        this.simTimeSec = simTimeSec;
        this.timestampStr = timestampStr;
        this.sourceName = sourceName;
        this.description = description;
        this.severity = severity;
        this.currentValue = currentValue;
        this.thresholdValue = thresholdValue;
    }
}
