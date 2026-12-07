# Smart Building Simulation & AC vs DC Distribution Efficiency Analysis

Master's Research Project (Proposal #30) — Grenoble INP – ESISAR  
Platform: Sweet Home 3D (v7.5) + Java Plugin (`.sh3p`) + Smart Devices Library (`.sh3f`) + Python Energy Pipeline

## Repository Structure

```text
SmartBuilding_AC_DC/
├── plugin/
│   ├── src/com/esisar/smartbuilding/
│   │   ├── SmartBuildingPlugin.java        # Plugin entry point
│   │   ├── OpenBmsDashboardAction.java     # Tools -> Smart Building Dashboard (6-tab BMS)
│   │   ├── OpenDashboardAction.java        # Tools -> Sensor Dashboard
│   │   ├── InspectModelAction.java         # Tools -> Inspect Model
│   │   ├── GenerateApartmentAction.java    # Tools -> Generate Reference Apartment
│   │   ├── bms/                            # BMS metadata, alerts, automation rules & UI
│   │   ├── sim/                            # Physics engine, model extractor & sensor types
│   │   └── ui/                             # Legacy sensor dashboard & historical chart
│   ├── tests/BmsTestSuite.java             # Automated Java BMS validation suite (17 checks)
│   ├── resources/
│   │   └── ApplicationPlugin.properties    # Sweet Home 3D plugin manifest
│   ├── build_furniture_library.py          # Generates SmartBuildingDevices.sh3f (.obj/.mtl/.png)
│   └── build_plugin.ps1                    # Compiles (--release 8), packages & deploys .sh3p + .sh3f
├── simulation/
│   ├── environment/building_sim.py         # Python room physics mirror (lux, T, RH, occupancy, W)
│   ├── energy/ac_dc_model.py               # AC (230V) vs. DC (48V / 380V) loss & efficiency model
│   ├── tests/test_models.py                # Automated validation suite (14 unit tests)
│   ├── results/ac_dc_comparison.csv        # 24h AC vs. DC comparison summary
│   └── run_analysis.py                     # Reproducible 24h simulation & AC/DC comparison runner
├── research/
│   └── literature_matrix/literature_matrix.csv
├── sweethome3d/
│   └── test_projects/                      # Sample .sh3d test projects
└── Literature_Review_Summary_Table.docx
```

## Quick Start

### 1. Build & Deploy the Sweet Home 3D Plugin & Device Library
```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
& ".\plugin\build_plugin.ps1"
```
Restart **Sweet Home 3D**:
- Left furniture catalog now includes **`Smart Sensors`** (`Light`, `Temperature`, `Humidity`, `Occupancy PIR`, `Power Meter`) and **`Smart Actuators`** (`Smart LED`, `Smart HVAC Split Unit`, `Motorized Blind`, `Smart Plug`, `SPE + PoDL Node`).
- Drag and drop devices into any building model, then open **Tools → Smart Building Dashboard** (6-tab BMS: Overview, AC/DC Energy Monitoring, Environmental Monitoring, Device Monitoring, Alerts & Events, Simulation Controls) or **Tools → Smart Building: Sensor Dashboard**.

### 2. Run Automated Validation Tests
```powershell
python .\simulation\tests\test_models.py
```

### 3. Run AC vs. DC Distribution Analysis
```powershell
python .\simulation\run_analysis.py
```
