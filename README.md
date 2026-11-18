# Smart Building Simulation & AC vs DC Distribution Efficiency Analysis

Master's Research Project — Grenoble INP – ESISAR  
Platform: Sweet Home 3D (v7.5) + Java Plugin + Python Energy/Plotting Pipeline

## Workspace Structure

```text
SmartBuilding_AC_DC/
├── sweethome3d/
│   ├── models/           # Final smart building .sh3d models
│   └── test_projects/    # Verification & test .sh3d projects
├── plugin/
│   ├── src/              # Java source code for Sweet Home 3D plugin
│   ├── resources/        # ApplicationPlugin.properties & plugin assets
│   └── build/            # Compiled classes & packaged .sh3p plugin
├── simulation/
│   ├── sensors/          # Virtual sensor models (lux, T, RH, occupancy, power)
│   ├── environment/      # Dynamic environmental engine
│   ├── energy/           # AC & DC distribution efficiency models
│   └── results/          # Simulation CSV outputs & logs
├── research/
│   ├── papers/           # Reference papers & notes
│   ├── literature_matrix/# SOTA comparison matrix
│   └── sota/             # State-of-the-Art review & pitch/slides
├── data/                 # Input datasets & weather/load profiles
├── plots/                # Generated Python matplotlib figures
└── documentation/        # Architecture notes, API findings & test reports
```

## Current Status
- [x] Phase 0: Sweet Home 3D 7.5 installed & launched; workspace initialized.
- [ ] Phase 0.4: Verify room/door/window creation and save `Smart_Building_Test.sh3d`.
- [ ] Phase 1: Investigate Sweet Home 3D Java Plugin API & build minimal plugin.
