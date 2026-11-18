package com.esisar.smartbuilding.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic environmental, occupancy, and electrical state for a single room.
 */
public class RoomEnvironmentState {
    public static class WindowState {
        public final String name;
        public final float xCm;
        public final float yCm;
        public final double areaM2;
        public final String orientation; // N, E, S, W
        public boolean open = false;
        public boolean blindsClosed = false;
        public double glazingTransmittance = 0.72; // Double-glazed clear glass
        public double shgc = 0.60;

        public WindowState(String name, float xCm, float yCm, double areaM2, String orientation) {
            this.name = name;
            this.xCm = xCm;
            this.yCm = yCm;
            this.areaM2 = areaM2;
            this.orientation = orientation;
        }
    }

    public static class LightState {
        public final String name;
        public boolean on = false;
        public double ratedPowerW = 12.0; // LED fixture default
        public double efficacyLmPerW = 95.0;

        public LightState(String name, double ratedPowerW) {
            this.name = name;
            this.ratedPowerW = ratedPowerW;
        }
    }

    public static class ApplianceState {
        public final String name;
        public boolean on = false;
        public double ratedPowerW;

        public ApplianceState(String name, double ratedPowerW, boolean on) {
            this.name = name;
            this.ratedPowerW = ratedPowerW;
            this.on = on;
        }
    }

    public final String roomName;
    public final double areaM2;
    public final double volumeM3;
    public final double exteriorWallAreaM2;
    public final float centerXCm;
    public final float centerYCm;

    public final List<WindowState> windows = new ArrayList<>();
    public final List<LightState> lights = new ArrayList<>();
    public final List<ApplianceState> appliances = new ArrayList<>();

    // Dynamic state variables
    public double indoorTempC = 21.0;
    public double indoorRhPct = 50.0;
    public double indoorLux = 0.0;
    public boolean occupied = false;
    public boolean autoLightingEnabled = true;
    public double luxThreshold = 300.0;
    public boolean hvacOn = false;
    public double hvacSetpointC = 21.5;

    // Power & Energy
    public double lightingPowerW = 0.0;
    public double hvacPowerW = 0.0;
    public double appliancePowerW = 0.0;
    public double totalPowerW = 0.0;
    public double cumulativeEnergyKwh = 0.0;

    public RoomEnvironmentState(String roomName, double areaM2, double volumeM3,
                                double exteriorWallAreaM2, float centerXCm, float centerYCm) {
        this.roomName = roomName;
        this.areaM2 = Math.max(areaM2, 1.0);
        this.volumeM3 = Math.max(volumeM3, 2.5);
        this.exteriorWallAreaM2 = Math.max(exteriorWallAreaM2, 0.0);
        this.centerXCm = centerXCm;
        this.centerYCm = centerYCm;
    }

    public boolean hasAnyOpenWindow() {
        for (WindowState w : windows) {
            if (w.open) return true;
        }
        return false;
    }

    public void setAllWindowsOpen(boolean open) {
        for (WindowState w : windows) w.open = open;
    }

    public void setAllBlindsClosed(boolean closed) {
        for (WindowState w : windows) w.blindsClosed = closed;
    }

    public void setAllLightsOn(boolean on) {
        for (LightState l : lights) l.on = on;
    }
}
