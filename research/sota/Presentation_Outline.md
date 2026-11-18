# Research Presentation Outline (Nov 19, 2026 — 10:00 AM)

**Title**: *Smart Building Modelling in Sweet Home 3D: Virtual Sensors & AC vs. DC Distribution Efficiency*  
**Presenter**: Master's Student, Embedded Systems Security — Grenoble INP – ESISAR

---

## Slide 1 — Motivation
- Buildings consume a major share of electricity, increasingly driven by **DC-native loads** (LEDs, inverter HVAC, IT) and **DC sources** (PV, batteries).
- Traditional 230 VAC distribution incurs repeated AC↔DC conversion losses.
- **Goal**: Build an interactive 3D smart-building demonstrator to evaluate AC vs. DC efficiency under identical dynamic conditions.

## Slide 2 — Research Problem
- How do dynamic environmental conditions (daylight, temperature, humidity) and occupancy affect building electrical loads—and **when does DC distribution actually outperform AC**?
- Need to avoid assuming DC is always better; voltage level (`48V` vs `380V`), cable resistance, and part-load converter efficiency matter.

## Slide 3 — State of the Art (2022–2026)
- Digital twins & IoT BEMS (*Energy & Buildings*, 2025; Vijayan et al., 2024).
- Daylight & occupancy-driven control in EnergyPlus / Modelica (2020–2022).
- LVDC vs. AC efficiency & part-load converter losses (Sustainability 2022; *IEEE Trans. Smart Grid* 2024; IEEE 2030.10.1-2023).

## Slide 4 — Limitations of Current Approaches
- 3D interior modelling tools lack dynamic sensor physics.
- Electrical AC/DC studies rarely tie load profiles to 3D room/window/occupancy dynamics.
- High-end co-simulation (EnergyPlus + Modelica) is heavy for rapid, visual prototyping.

## Slide 5 — Proposed Architecture
- **Sweet Home 3D (v7.5)** + **Custom Java Plugin (`.sh3p`)**: 3D geometry extraction, virtual sensors, live Swing dashboard, CSV export.
- **Python Energy & Plotting Pipeline**: Evaluates 230 VAC, 48 VDC, and 380 VDC on identical load profiles + automated validation suite.

## Slide 6 — Sweet Home 3D Implementation *(Completed)*
- Installed Sweet Home 3D 7.5; built `SmartBuildingSim.sh3p` plugin.
- Generated 71.50 m² 5-room reference apartment (`Living Room`, `Kitchen`, `Bedroom 1`, `Bedroom 2`, `Bathroom`) with N/S/E/W windows, doors, lights, and appliances.

## Slide 7 — Virtual Sensor System *(Completed)*
- Implemented 5 sensor types (`LUX`, `TEMPERATURE`, `HUMIDITY`, `OCCUPANCY`, `POWER`) with 3D markers in Sweet Home 3D.
- Physically motivated models: distance-attenuated daylight (distinguishing glass transmittance/blinds from window opening), thermal balance ($C\,dT/dt$), Magnus humidity balance, and occupancy-driven lighting.

## Slide 8 — Dynamic Simulation & Dashboard *(Completed)*
- Live Swing Dashboard with `Start/Pause/Reset`, time-of-day & weather sliders, per-room controls, historical chart, CSV export, and 3 repeatable scenario presets.
- 14/14 automated Python unit/physics tests passing (`test_models.py`).

## Slide 9 — AC vs. DC Distribution Methodology & Preliminary Results *(Completed in Python)*
- Fair comparison on identical 24h load (`93.761 kWh`):
  - **230V AC**: `87.49%` overall efficiency (`107.170 kWh` source).
  - **48V DC (Grid)**: `54.94%` efficiency (high $I^2R$ cable losses at ~6 kW HVAC load on 2.5 mm² wire).
  - **380V DC (Grid)**: `90.77%` efficiency (`+3.61%` savings vs. 230V AC).

## Slide 10 — Project Status & Future Work
- **Completed**: SH3D setup, Java plugin + 5-room model, 5 virtual sensor types, live dashboard + CSV export, Python AC/DC model + 10 plots + 14 unit tests, initial SOTA review.
- **Work in Progress**: Direct live streaming/coupling of exported SH3D CSV runs into multi-day weather/occupancy profiles; visual slide deck polish.
- **Proposed Future Work**: Calibration against EnergyPlus/DIALux, PV + Battery DC microgrid dispatch, and Embedded Systems Security threat analysis (sensor spoofing / BEMS resilience).
