# Smart Building Simulation & AC vs DC Distribution Efficiency Analysis

Master's Research Project — Grenoble INP – ESISAR  
Platform: Sweet Home 3D (v7.5) + Java Plugin (`.sh3p`) + Python Energy & Plotting Pipeline

## Workspace Structure

```text
SmartBuilding_AC_DC/
├── sweethome3d/
│   ├── models/           # Reference apartment (.sh3d)
│   └── test_projects/    # Smart_Building_Test.sh3d
├── plugin/
│   ├── src/              # Java plugin, physics engine & Swing dashboard
│   ├── resources/        # ApplicationPlugin.properties
│   ├── build_plugin.ps1  # Compiles (--release 8), packages .sh3p & deploys
│   └── build/            # Compiled classes & SmartBuildingSim.sh3p
├── simulation/
│   ├── environment/      # Python mirror of room physics (building_sim.py)
│   ├── energy/           # AC vs. DC distribution efficiency model (ac_dc_model.py)
│   ├── tests/            # Automated validation suite (test_models.py)
│   ├── results/          # CSV outputs (ac_dc_comparison.csv, simulation_log.csv)
│   └── run_analysis.py   # 24h simulation, AC/DC comparison & 10-plot generator
├── research/
│   ├── literature_matrix/# literature_matrix.csv (10 verified papers)
│   └── sota/             # SOTA_Review.md, Presentation_Outline.md, Three_Minute_Pitch.md
├── plots/                # 10 matplotlib PNG figures (01..10)
└── documentation/        # Phase 1, 2, 3-5, 6, and 8 technical documentation
```

## Quick Start

### 1. Build & Deploy the Sweet Home 3D Plugin
```powershell
& "C:\Users\KIIT\Documents\Sweet Home 3D\SmartBuilding_AC_DC\plugin\build_plugin.ps1"
```
Restart Sweet Home 3D and use **Tools →**:
- `Smart Building: Generate Reference Apartment`
- `Smart Building: Inspect Model`
- `Smart Building: Sensor Dashboard`

### 2. Run Automated Validation Tests (Phase 8)
```powershell
python "C:\Users\KIIT\Documents\Sweet Home 3D\SmartBuilding_AC_DC\simulation\tests\test_models.py"
```

### 3. Run AC vs. DC Analysis & Generate All 10 Plots (Phases 6 & 9)
```powershell
python "C:\Users\KIIT\Documents\Sweet Home 3D\SmartBuilding_AC_DC\simulation\run_analysis.py"
```
