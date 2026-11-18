# Phase 6: AC vs. DC Distribution Efficiency Methodology

## 1. Fair Comparison Principle
Both AC and DC distribution architectures serve **identical** building geometry, environmental conditions, occupancy schedules, and end-use appliance/lighting/HVAC demand (`E_load = 93.761 kWh` over the 24-hour reference scenario). Only the electrical distribution topology, voltage level, cable losses, and power-conversion stages differ.

## 2. Governing Equations
- **Current**:
  - AC: $I = \frac{P_{\text{stage}}}{V_{\text{rms}} \cdot \text{PF}}$
  - DC: $I = \frac{P_{\text{stage}}}{V_{\text{dc}}}$
- **Cable Joule Losses** (2-conductor loop $R_{\text{loop}} = 2 \cdot R_{\text{per\_m}} \cdot L$, with $2.5\,\text{mm}^2$ Cu at $0.00741\,\Omega/\text{m}$, $L = 15\,\text{m}$):
  $$P_{\text{cable}} = I^2 R_{\text{loop}}$$
- **Converter Losses**:
  $$P_{\text{conv}} = P_{\text{out}}\left(\frac{1}{\eta(\text{load})} - 1\right) + P_{\text{standby}}$$
- **Distribution Efficiency**:
  $$\eta_{\text{dist}} = \frac{P_{\text{load}}}{P_{\text{source}}} \times 100\%$$
- **Cumulative Energy**:
  $$E = \int P(t)\,dt$$

## 3. Observed 24-Hour Comparison Results (`simulation/results/ac_dc_comparison.csv`)

| Architecture | Load Energy (kWh) | Source Energy (kWh) | Overall Efficiency (%) | Savings vs. 230V AC |
|---|---|---|---|---|
| 230V AC (Grid, PF=0.92) | 93.761 | 107.170 | 87.49% | Baseline |
| 48V DC (Grid Rectifier) | 93.761 | 170.653 | 54.94% | -59.24% (cable-loss dominated) |
| 380V DC (Grid Rectifier) | 93.761 | 103.297 | **90.77%** | **+3.61%** |
| 48V DC (Local PV/DC Bus) | 93.761 | 161.986 | 57.88% | -51.15% (cable-loss dominated) |

### Key Scientific Insight
DC is **not** automatically more efficient than AC:
- At **48V DC**, high-power HVAC loads (~6 kW total) over 15 m residential `2.5 mm²` copper feeders produce large $I^2R$ cable losses, making 48V DC **less efficient** than 230V AC.
- At **380V DC**, current drops by ~8× compared to 48V DC, keeping cable losses negligible while eliminating redundant per-appliance AC/DC rectification stages, yielding **+3.61% net energy savings** over 230V AC.
