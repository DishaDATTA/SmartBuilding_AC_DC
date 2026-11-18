# Phases 3–5: Virtual Sensor Models, Physics Equations & Assumptions

## 1. Light Intensity Sensor (lux)
- **Outdoor Illuminance**: Derived from time of day `t ∈ [6, 19]`:
  `E_out(t) = 2 + 65000 * sin(π * (t - 6) / 13)^1.3` (or manual override).
- **Window Transmission**:
  `τ_eff = τ_glazing * (blindsClosed ? 0.15 : 1.0)` with `τ_glazing = 0.72` (double-glazed clear glass).
  *Key physical distinction*: Opening a window does **not** alter `τ_glazing` (the glass was already transmitting daylight); shading/blinds and glazing properties control daylight attenuation, whereas window opening controls ventilation.
- **Distance Attenuation**:
  For each window in the room, `E_daylight += E_out * F_orient * τ_eff * (A_win / A_room) * 0.45 / (1 + 0.28 * d²)`, where `d` is the horizontal distance (m) from window to sensor `(x, y)`.
- **Artificial Lighting**:
  `E_art = Σ (P_light * η_lm_per_W * 0.65) / A_room` with `η_lm_per_W = 95 lm/W` (LED).

## 2. Temperature Sensor (°C)
Room thermal energy balance:
`C_room * dT/dt = Q_solar + Q_internal + Q_HVAC + Q_ventilation - Q_losses`
- `C_room = 3.0 * ρ_air * c_p * V_room` (`ρ_air = 1.20 kg/m³`, `c_p = 1005 J/(kg·K)`).
- `Q_solar = Σ A_win * SHGC * (blindsClosed ? 0.25 : 1.0) * I_solar(t, orient)` (`SHGC = 0.60`).
- `Q_internal = (occupied ? 100 W : 0) + 0.8 * P_light + 0.9 * P_appliance`.
- `Q_ventilation = ρ_air * c_p * (ACH * V_room / 3600) * (T_out - T_in)`, with `ACH = 4.5 h⁻¹` (window open) vs `0.4 h⁻¹` (window closed).
- `Q_losses = (U_wall * A_ext_wall + U_win * A_win) * (T_in - T_out)` (`U_wall = 0.35`, `U_win = 1.80 W/m²·K`).
- `Q_HVAC`: proportional thermostatic control (`COP = 3.0`, max `1200 W` electrical).
*Disclaimer*: This is a simplified lumped-capacitance grey-box model for control/load-profile prototyping, not a validated EnergyPlus/TRNSYS building-physics simulation.

## 3. Relative Humidity Sensor (% RH)
- Converts indoor and outdoor `(T, RH)` to absolute vapor density `ρ_v` (`g/m³`) via the Magnus saturation vapor pressure formula.
- Integrates ventilation vapor exchange `V_dot * (ρ_v,out - ρ_v,in)` plus occupant moisture generation (`55 g/h`, plus `180 g/h` in Bathroom when occupied), then converts back to `% RH` at the updated `T_in`.

## 4. Occupancy & Power Sensors
- Occupancy (`bool`) drives internal heat/moisture gains and automatic lighting (`< 300 lux` threshold).
- Power (`W`) sums `P_lighting + P_HVAC + P_appliances`; energy (`kWh`) integrates `∫ P(t) dt`.
