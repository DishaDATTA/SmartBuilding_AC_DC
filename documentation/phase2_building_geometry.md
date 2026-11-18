# Phase 2: Smart Building Geometry & Parameter Specification

## 1. Reference Apartment Layout (`Smart_Building_Model.sh3d`)
Total footprint: **11.0 m × 6.5 m = 71.50 m²**, ceiling height: **2.60 m** (total conditioned volume: **185.90 m³**).

| Room | Bounds (cm) | Dimensions (m) | Floor Area (m²) | Volume (m³) | Exterior Orientation |
|---|---|---|---|---|---|
| Bedroom 1 | X: 0–400, Y: 0–350 | 4.0 × 3.5 | 14.00 | 36.40 | North / West |
| Bedroom 2 | X: 400–750, Y: 0–350 | 3.5 × 3.5 | 12.25 | 31.85 | North |
| Kitchen | X: 750–1100, Y: 0–350 | 3.5 × 3.5 | 12.25 | 31.85 | North / East |
| Bathroom | X: 0–250, Y: 350–650 | 2.5 × 3.0 | 7.50 | 19.50 | West / South |
| Living Room | X: 250–1100, Y: 350–650 | 8.5 × 3.0 | 25.50 | 66.30 | South / East |

Coordinate convention in Sweet Home 3D:
- `100 cm = 1.0 m`
- `+X` = East, `-X` = West, `-Y` = North, `+Y` = South (matches default North compass at top `-Y`).

## 2. Extractable vs. External Physical Parameters

| Parameter | Source | Notes |
|---|---|---|
| Room polygon, area, centroid | Sweet Home 3D (`Room`) | Extracted directly (`cm²` → `m²`) |
| Wall length, thickness, height, endpoints | Sweet Home 3D (`Wall`) | Extracted directly (`cm` → `m`) |
| Window/Door position, width, height, angle | Sweet Home 3D (`HomeDoorOrWindow`) | Extracted directly; azimuth derived from angle/wall |
| Light fixture position & dimmer level | Sweet Home 3D (`HomeLight`) | `getPower()` is 0.0–1.0 normalized |
| Appliance/Sensor X/Y/Z position | Sweet Home 3D (`HomePieceOfFurniture`) | Extracted directly |
| Window glazing transmittance (`τ`) & SHGC | **Simulation metadata** | Not in SH3D model; default `τ = 0.72` (double glazing), `SHGC = 0.60` |
| Window open/closed state & blind shading | **Simulation state** | Controlled dynamically in plugin dashboard |
| Wall U-value (`W/m²·K`) & thermal capacitance (`C`) | **Simulation metadata** | Exterior `U = 0.35`, interior `U = 1.8`, air+furniture `C` |
| Rated electrical power (`W`) & AC/DC type | **Simulation metadata** | Assigned per light/appliance (e.g., LED 12W, HVAC 1200W, Fridge 120W) |
