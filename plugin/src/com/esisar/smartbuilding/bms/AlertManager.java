package com.esisar.smartbuilding.bms;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages active alerts and full historical event log with deduplication.
 */
public class AlertManager {
    private long nextId = 1;
    private final List<AlertRecord> activeAlerts = new ArrayList<>();
    private final List<AlertRecord> eventHistory = new ArrayList<>();
    private final Map<String, AlertRecord> activeByKey = new HashMap<>();
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss");

    /**
     * Raises an alert only if an unresolved alert with the same alertKey does not already exist.
     */
    public synchronized void raise(String alertKey, double simTimeSec, String sourceName,
                                   String description, AlertRecord.Severity severity,
                                   String currentValue, String thresholdValue) {
        AlertRecord existing = activeByKey.get(alertKey);
        if (existing != null && !existing.resolved) {
            return; // Avoid duplicate alerts for the same unresolved condition
        }
        String ts = timeFmt.format(new Date()) + String.format(" (t=%.0fs)", simTimeSec);
        AlertRecord rec = new AlertRecord(
            nextId++, alertKey, simTimeSec, ts, sourceName, description,
            severity, currentValue, thresholdValue
        );
        activeByKey.put(alertKey, rec);
        activeAlerts.add(0, rec);
        eventHistory.add(0, rec);
    }

    /**
     * Marks an active alert key as resolved when its condition returns to normal.
     */
    public synchronized void resolve(String alertKey) {
        AlertRecord existing = activeByKey.get(alertKey);
        if (existing != null && !existing.resolved) {
            existing.resolved = true;
        }
    }

    public synchronized void acknowledgeById(long id) {
        for (AlertRecord r : activeAlerts) {
            if (r.id == id) {
                r.acknowledged = true;
                break;
            }
        }
    }

    public synchronized void clearResolved() {
        // Removes resolved alerts from active list while preserving full eventHistory
        activeAlerts.removeIf(r -> r.resolved);
        activeByKey.entrySet().removeIf(e -> e.getValue().resolved);
    }

    public synchronized void clearAllActive() {
        activeAlerts.clear();
        activeByKey.clear();
    }

    public synchronized List<AlertRecord> getActiveAlerts() {
        return new ArrayList<>(activeAlerts);
    }

    public synchronized List<AlertRecord> getEventHistory() {
        return new ArrayList<>(eventHistory);
    }

    public synchronized int countUnresolved(AlertRecord.Severity sev) {
        int c = 0;
        for (AlertRecord r : activeAlerts) {
            if (!r.resolved && r.severity == sev) c++;
        }
        return c;
    }
}
