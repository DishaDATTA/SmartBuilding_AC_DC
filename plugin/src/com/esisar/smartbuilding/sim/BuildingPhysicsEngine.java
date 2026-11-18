package com.esisar.smartbuilding.sim;

/**
 * Physically motivated, simplified room-level environmental and energy simulation engine.
 * Models:
 *   1. Daylight + artificial illuminance (lux)
 *   2. Thermal energy balance: C dT/dt = Q_solar + Q_internal + Q_HVAC + Q_ventilation - Q_losses
 *   3. Moisture balance (relative humidity % RH via saturation vapor pressure)
 *   4. Occupancy-driven lighting, HVAC, and appliance electrical loads (W, kWh)
 */
public class BuildingPhysicsEngine {
    // Physical constants
    private static final double RHO_AIR = 1.20;      // kg/m^3
    private static final double CP_AIR = 1005.0;     // J/(kg*K)
    private static final double U_EXT_WALL = 0.35;   // W/(m^2*K) insulated exterior wall
    private static final double U_WINDOW = 1.80;     // W/(m^2*K) double-glazed window
    private static final double ACH_CLOSED = 0.40;   // 1/h infiltration when windows closed
    private static final double ACH_OPEN = 4.50;     // 1/h natural ventilation when window open
    private static final double HVAC_COP = 3.0;      // Heat pump / split-system COP
    private static final double HVAC_MAX_ELEC_W = 1200.0;

    public double timeOfDayHours = 12.0;        // 0..24
    public double outdoorLuxOverride = -1.0;    // < 0 means derive from timeOfDayHours
    public double outdoorTempC = 18.0;
    public double outdoorRhPct = 55.0;
    public double simulationTimeSec = 0.0;

    /**
     * Returns outdoor horizontal illuminance (lux) either from manual override
     * or a smooth solar-elevation model for timeOfDayHours (sunrise ~6:30, sunset ~18:30).
     */
    public double getEffectiveOutdoorLux() {
        if (outdoorLuxOverride >= 0.0) {
            return outdoorLuxOverride;
        }
        if (timeOfDayHours < 6.0 || timeOfDayHours > 19.0) {
            return 2.0; // Nighttime / twilight residual
        }
        double solarPhase = Math.sin(Math.PI * (timeOfDayHours - 6.0) / 13.0);
        return 2.0 + 65000.0 * Math.pow(Math.max(0.0, solarPhase), 1.3);
    }

    /**
     * Estimates solar irradiance (W/m^2) incident on a vertical window of given orientation.
     */
    public double getSolarIrradianceWm2(String orientation) {
        double outLux = getEffectiveOutdoorLux();
        double ghiWm2 = outLux / 110.0; // Luminous efficacy approximation ~110 lm/W
        double orientFactor = getOrientationFactor(orientation);
        return ghiWm2 * orientFactor;
    }

    private double getOrientationFactor(String orientation) {
        if (orientation == null) return 0.35;
        switch (orientation.toUpperCase()) {
            case "S":
                return 0.75; // High southern exposure
            case "E":
                return (timeOfDayHours < 13.0) ? 0.70 : 0.25;
            case "W":
                return (timeOfDayHours >= 12.0) ? 0.70 : 0.25;
            case "N":
            default:
                return 0.22; // Diffuse sky component only
        }
    }

    /**
     * Computes illuminance (lux) at a specific (xCm, yCm) sensor position inside a room.
     * Note: Opening a window does NOT increase glass transmittance (glass already transmits
     * daylight); blinds/shading and glazing transmittance control daylight attenuation.
     */
    public double computeSensorLux(RoomEnvironmentState room, float sensorXCm, float sensorYCm) {
        double outLux = getEffectiveOutdoorLux();
        double daylightLux = 0.0;

        for (RoomEnvironmentState.WindowState w : room.windows) {
            double orientFactor = getOrientationFactor(w.orientation);
            double blindFactor = w.blindsClosed ? 0.15 : 1.0;
            double effectiveTransmittance = w.glazingTransmittance * blindFactor;

            // Distance from window to sensor in meters
            double dxM = (sensorXCm - w.xCm) / 100.0;
            double dyM = (sensorYCm - w.yCm) / 100.0;
            double distM = Math.sqrt(dxM * dxM + dyM * dyM);

            // Simplified daylight factor attenuated by distance from window
            double areaRatio = w.areaM2 / room.areaM2;
            double distanceAttenuation = 1.0 / (1.0 + 0.28 * distM * distM);
            daylightLux += outLux * orientFactor * effectiveTransmittance * areaRatio * 0.45 * distanceAttenuation;
        }

        // Artificial lighting contribution (assumed uniform across room)
        double artFluxLm = 0.0;
        for (RoomEnvironmentState.LightState l : room.lights) {
            if (l.on) {
                artFluxLm += l.ratedPowerW * l.efficacyLmPerW * 0.65; // 0.65 utilization factor
            }
        }
        double artLux = artFluxLm / room.areaM2;
        return daylightLux + artLux;
    }

    /**
     * Advances room physics by dtSec seconds.
     */
    public void stepRoom(RoomEnvironmentState room, double dtSec) {
        if (dtSec <= 0) return;

        // 1. Daylight check (before auto-lighting decision)
        double daylightOnlyLux = computeDaylightOnlyLux(room, room.centerXCm, room.centerYCm);
        if (room.autoLightingEnabled) {
            if (room.occupied && daylightOnlyLux < room.luxThreshold) {
                room.setAllLightsOn(true);
            } else if (!room.occupied || daylightOnlyLux >= room.luxThreshold + 50.0) {
                room.setAllLightsOn(false);
            }
        }

        room.indoorLux = computeSensorLux(room, room.centerXCm, room.centerYCm);

        // 2. Electrical loads
        double pLight = 0.0;
        for (RoomEnvironmentState.LightState l : room.lights) {
            if (l.on) pLight += l.ratedPowerW;
        }
        room.lightingPowerW = pLight;

        double pApp = 0.0;
        for (RoomEnvironmentState.ApplianceState a : room.appliances) {
            if (a.on) pApp += a.ratedPowerW;
        }
        room.appliancePowerW = pApp;

        // 3. HVAC thermal power (proportional thermostatic control)
        double qHvacThermalW = 0.0;
        double pHvacElecW = 0.0;
        if (room.hvacOn) {
            double errorC = room.hvacSetpointC - room.indoorTempC;
            if (Math.abs(errorC) > 0.2) {
                double maxThermalW = HVAC_MAX_ELEC_W * HVAC_COP;
                qHvacThermalW = Math.max(-maxThermalW, Math.min(maxThermalW, errorC * 1200.0));
                pHvacElecW = Math.abs(qHvacThermalW) / HVAC_COP;
            }
        }
        room.hvacPowerW = pHvacElecW;
        room.totalPowerW = room.lightingPowerW + room.hvacPowerW + room.appliancePowerW;
        room.cumulativeEnergyKwh += (room.totalPowerW * (dtSec / 3600.0)) / 1000.0;

        // 4. Thermal balance: C dT/dt = Q_solar + Q_internal + Q_HVAC + Q_ventilation - Q_losses
        double cRoom = (RHO_AIR * CP_AIR * room.volumeM3) * 3.0; // Air + thermal mass multiplier
        double qSolar = 0.0;
        double totalWindowArea = 0.0;
        for (RoomEnvironmentState.WindowState w : room.windows) {
            totalWindowArea += w.areaM2;
            double blindFactor = w.blindsClosed ? 0.25 : 1.0;
            qSolar += w.areaM2 * w.shgc * blindFactor * getSolarIrradianceWm2(w.orientation);
        }

        double qInternal = (room.occupied ? 100.0 : 0.0) + room.lightingPowerW * 0.8 + room.appliancePowerW * 0.9;
        double ach = room.hasAnyOpenWindow() ? ACH_OPEN : ACH_CLOSED;
        double vDotM3s = (ach * room.volumeM3) / 3600.0;
        double qVent = RHO_AIR * CP_AIR * vDotM3s * (outdoorTempC - room.indoorTempC);

        double uaEnvelope = U_EXT_WALL * room.exteriorWallAreaM2 + U_WINDOW * totalWindowArea;
        double qLosses = uaEnvelope * (room.indoorTempC - outdoorTempC);

        double dTdt = (qSolar + qInternal + qHvacThermalW + qVent - qLosses) / cRoom;
        double prevTempC = room.indoorTempC;
        room.indoorTempC += dTdt * dtSec;

        // 5. Moisture balance (absolute humidity g/m^3 -> % RH via Magnus equation)
        double absHumIn = rhToAbsHumidityGm3(room.indoorRhPct, prevTempC);
        double absHumOut = rhToAbsHumidityGm3(outdoorRhPct, outdoorTempC);
        double moistureGenGs = room.occupied ? (55.0 / 3600.0) : 0.0;
        if (room.roomName.toLowerCase().contains("bath") && room.occupied) {
            moistureGenGs += 180.0 / 3600.0;
        }
        double dAbsHumDt = (vDotM3s * (absHumOut - absHumIn) + moistureGenGs) / room.volumeM3;
        double newAbsHum = Math.max(0.5, absHumIn + dAbsHumDt * dtSec);
        room.indoorRhPct = Math.max(5.0, Math.min(99.0, absHumidityGm3ToRh(newAbsHum, room.indoorTempC)));
    }

    private double computeDaylightOnlyLux(RoomEnvironmentState room, float xCm, float yCm) {
        double outLux = getEffectiveOutdoorLux();
        double daylightLux = 0.0;
        for (RoomEnvironmentState.WindowState w : room.windows) {
            double orientFactor = getOrientationFactor(w.orientation);
            double blindFactor = w.blindsClosed ? 0.15 : 1.0;
            double effectiveTransmittance = w.glazingTransmittance * blindFactor;
            double dxM = (xCm - w.xCm) / 100.0;
            double dyM = (yCm - w.yCm) / 100.0;
            double distM = Math.sqrt(dxM * dxM + dyM * dyM);
            double areaRatio = w.areaM2 / room.areaM2;
            double distanceAttenuation = 1.0 / (1.0 + 0.28 * distM * distM);
            daylightLux += outLux * orientFactor * effectiveTransmittance * areaRatio * 0.45 * distanceAttenuation;
        }
        return daylightLux;
    }

    private static double saturationVaporPressurePa(double tempC) {
        return 610.78 * Math.exp((17.27 * tempC) / (tempC + 237.3));
    }

    private static double rhToAbsHumidityGm3(double rhPct, double tempC) {
        double pv = (rhPct / 100.0) * saturationVaporPressurePa(tempC);
        return (2.16679 * pv) / (tempC + 273.15);
    }

    private static double absHumidityGm3ToRh(double absHumGm3, double tempC) {
        double pv = (absHumGm3 * (tempC + 273.15)) / 2.16679;
        return 100.0 * pv / saturationVaporPressurePa(tempC);
    }
}
