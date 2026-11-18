# Phase 8: Software Testing and Validation Report

## 1. Automated Unit & Physics Validation (`simulation/tests/test_models.py`)
Executed via:
```powershell
python simulation/tests/test_models.py
```
**Result**: `Ran 14 tests in 0.005s — OK` (all 14 tests passed, 0 skipped).

### Verified Test Coverage
1. **Light Sensor (`TestLightSensor`)**:
   - `test_dark_environment`: 0 lux at `outdoor_lux = 0` with lights off.
   - `test_bright_vs_dim_outdoor`: linear scaling between 5,000 lx and 50,000 lx.
   - `test_window_orientation_south_gt_north`: South-facing room > North-facing room at noon.
   - `test_sensor_distance_attenuation`: 0.5 m from window > 4.0 m from window.
   - `test_artificial_lights_and_blinds_vs_window_open`: opening a window leaves glass daylight transmission unchanged; closing blinds reduces daylight; switching lights on increases indoor lux.
2. **Temperature Sensor (`TestTemperatureSensor`)**:
   - `test_constant_temperature_no_gains`: steady state when `T_in == T_out` and zero gains.
   - `test_window_open_cools_faster_than_closed`: open window (`ACH = 4.5 h⁻¹`) cools faster than closed (`ACH = 0.4 h⁻¹`).
   - `test_hvac_heating`: HVAC increases indoor temperature toward setpoint and records electrical power.
   - `test_solar_heat_gain`: high outdoor solar irradiance raises indoor temperature.
3. **Humidity & Power (`TestHumidityAndPower`)**:
   - `test_humidity_rises_with_humid_outdoor_and_occupancy`: `% RH` rises with humid outdoor ventilation + occupant moisture.
   - `test_occupancy_auto_lighting_and_appliances`: occupancy triggers auto-lighting below 300 lx and sums lighting + appliance loads.
4. **AC/DC Distribution (`TestAcDcDistribution`)**:
   - `test_analytical_cable_loss_and_efficiency`: exact match to analytical $I^2R = 20.0\,\text{W}$ and $\eta = 1000/1020 \times 100\%$.
   - `test_higher_voltage_reduces_cable_losses`: 380V DC exhibits lower cable loss and higher efficiency than 48V DC.
   - `test_identical_load_profiles_across_architectures`: identical `e_load_kwh` enforced across AC and DC runs.

## 2. Limits of Validation
- The thermal, daylight, and moisture models are simplified single-zone/room lumped-parameter models rather than calibrated against EnergyPlus, Radiance/DIALux, or physical building telemetry.
- Sweet Home 3D GUI interactions (apartment generation, dashboard rendering, CSV export) were verified interactively inside Sweet Home 3D 7.5.
