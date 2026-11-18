# State of the Art: Smart Building Modelling, Environmental Sensor Integration and AC/DC Power Distribution Efficiency

## 1. Introduction & Scope
Modern residential and commercial buildings account for a substantial share of global electricity consumption, while rapidly shifting toward DC-native loads (LED lighting, variable-speed inverter HVAC, IT/electronics) and DC-native distributed energy resources (solar PV, battery storage). Evaluating whether Low-Voltage DC (LVDC) distribution outperforms conventional 230 VAC distribution requires coupling **3D building geometry**, **dynamic environmental & occupancy sensing**, and **power-electronics / cable loss modelling** under identical operating conditions.

## 2. Thematic Review (Areas A–E)

### Area A: Smart Building Architectures & Digital Twins
Recent work couples IoT sensor networks with Building Digital Twins to transition from static CAD/BIM models to real-time operational monitoring (*Energy & Buildings*, Vol. 328, 115151, 2025; Vijayan et al., 2024, DOI: `10.58482/ijersem.v2i3.16`; Zhao, 2025, DOI: `10.2991/978-94-6463-658-1_19`). However, most digital twin architectures focus on cloud telemetry or conceptual BEMS pipelines rather than lightweight, open-source 3D interior modelling tools accessible for rapid prototyping.

### Area B: Environmental Sensing & Daylight Harvesting
Illuminance, temperature, humidity, and occupancy sensors drive both Indoor Environmental Quality (IEQ) and load profiles. Studies using EnergyPlus (DOI: `10.1016/j.enbuild.2022.112443`, 2022) and coupled Modelica/Radiance frameworks (DOI: `10.1016/j.autcon.2020.103450`, 2020) demonstrate that daylight-linked dimming and occupancy feedback significantly reduce lighting and cooling energy. Yet, physical sensor placement relative to window orientation and shading is rarely exposed interactively inside user-friendly 3D interior editors.

### Area C: Building Energy Management Systems (BEMS)
Reviews of microgrid EMS (AIMS Energy, 2023, DOI: `10.3934/energy.2023049`) and hybrid storage coordination (*Energy Storage*, 2024, DOI: `10.1002/est2.556`) highlight how occupancy-driven HVAC/lighting schedules and demand response shape dynamic load profiles.

### Area D: AC versus DC Distribution Efficiency
Recent comparative literature (Sustainability, 2022, DOI: `10.3390/su14063597`; *IEEE Trans. Smart Grid*, 2024, DOI: `10.1109/TSG.2024.3350125`) and standardization efforts (**IEEE 2030.10.1-2023** for SELV/LVDC household microgrids) show that:
1. DC eliminates redundant AC/DC rectification stages for electronic/LED/inverter loads and removes reactive power and skin-effect losses.
2. **However, DC is not universally superior**: part-load converter efficiency drops at light loads, and **48 V DC** suffers quadratic $I^2R$ cable losses under high-power loads (e.g., HVAC), whereas higher DC bus voltages (e.g., **380 V DC**) substantially reduce conductor losses.

### Area E: Simulation Tool Comparison

| Tool | Primary Strength | Limitations for This Project | Role in Proposed Workflow |
|---|---|---|---|
| **Sweet Home 3D** | Intuitive 3D interior modelling, Java Plugin API | No native physics, daylighting, or electrical solver | **3D Geometry + Interactive Java Sensor/Dashboard Plugin** |
| **EnergyPlus / OpenStudio** | Validated whole-building thermal & HVAC physics | Steep setup; no native AC/DC cable/converter loss model | Reference benchmark for future calibration |
| **DIALux evo** | High-accuracy interior daylight & artificial lighting | Closed-source; no thermal or AC/DC electrical model | Reference benchmark for lighting validation |
| **MATLAB / Simulink** | Detailed power-electronics & converter transients | Proprietary; weak 3D architectural geometry workflow | Alternative for detailed converter-level studies |
| **Modelica** | Equation-based multi-physics co-simulation | High complexity; no interactive 3D floorplan editor | Future co-simulation target |

## 3. Literature Matrix
See [literature_matrix.csv](file:///c:/Users/KIIT/Documents/Sweet%20Home%203D/SmartBuilding_AC_DC/research/literature_matrix/literature_matrix.csv) for the structured 10-paper comparison table.

## 4. Identified Research Gaps
1. **Geometry–Sensor–Electrical Disconnect**: 3D interior CAD tools lack dynamic environmental sensors, while power-distribution studies rarely derive load profiles from 3D room/window geometry and occupancy.
2. **Unfair or Static AC/DC Comparisons**: Many studies assume constant converter efficiencies or static loads rather than testing identical dynamic environmental & occupancy profiles across both AC and DC.
3. **Lack of Accessible Reproducible Demonstrators**: High-end co-simulation (EnergyPlus + Modelica) has a steep barrier, creating a need for a modular, open-source demonstrator linking 3D architecture to AC/DC efficiency analysis.

## 5. Proposed Contribution
This project delivers an end-to-end, reproducible **Sweet Home 3D Java Plugin + Python AC/DC Energy Pipeline** that:
1. Extracts real 3D room, wall, window, light, and appliance geometry from Sweet Home 3D.
2. Simulates dynamic virtual sensors (`lux`, `°C`, `% RH`, `occupancy`, `W`) responding to weather, window/blind state, and occupancy.
3. Evaluates **230 VAC**, **48 VDC**, and **380 VDC** architectures on **identical** dynamic load profiles, quantifying cable $I^2R$ losses, part-load converter losses, and net energy savings.
