"""
AC vs. DC Electrical Distribution Efficiency Model (Phase 6).

Evaluates identical smart-building load profiles (Lighting, HVAC, Appliances)
under different electrical distribution architectures:
  - 230 V AC (50 Hz) conventional residential distribution
  - 48 V DC (Low-Voltage DC) via central rectifier or local DC source
  - 380 V DC (High-Voltage DC bus) via central rectifier or local DC source

Equations:
  - Cable current:
      AC: I = P_stage / (V_rms * PF)
      DC: I = P_stage / V_dc
  - Cable Joule losses (round-trip 2-conductor resistance R_loop = 2 * R_per_m * L):
      P_cable = I^2 * R_loop
  - Converter losses:
      P_conv = P_out * (1 / eta - 1) + P_standby
  - Efficiency:
      eta_dist = (P_load / P_source) * 100 %
  - Cumulative energy:
      E = sum(P * dt_hours) / 1000  [kWh]
"""

from dataclasses import dataclass
from typing import Dict, List


@dataclass(frozen=True)
class LoadBreakdown:
    """Identical end-use electrical load at a single timestep [W]."""
    lighting_w: float
    hvac_w: float
    appliance_w: float

    @property
    def total_w(self) -> float:
        return self.lighting_w + self.hvac_w + self.appliance_w


@dataclass(frozen=True)
class DistributionResult:
    p_load_w: float
    p_cable_loss_w: float
    p_converter_loss_w: float
    p_source_w: float
    efficiency_pct: float


@dataclass(frozen=True)
class ArchitectureConfig:
    name: str
    is_dc: bool
    voltage_v: float
    power_factor: float             # 1.0 for DC; e.g., 0.92-0.98 for AC
    cable_length_m: float           # Average one-way feeder length from panel to room
    cable_r_ohm_per_m: float        # Single-conductor resistance (e.g. 2.5 mm^2 Cu ~ 0.00741 ohm/m)
    has_central_rectifier: bool     # True for grid-fed DC; False for native DC microgrid / AC grid
    central_rect_rated_w: float
    central_rect_peak_eff: float    # e.g., 0.96
    lighting_conv_eff: float        # AC/DC driver (~0.88) vs DC/DC LED driver (~0.95)
    hvac_conv_eff: float            # AC/DC+Inverter (~0.91) vs DC/DC+Inverter (~0.96)
    appliance_conv_eff: float       # AC/DC PSU (~0.87) vs DC/DC PSU (~0.94)
    standby_loss_w: float = 4.0     # Base control/metering standby


def central_converter_efficiency(load_w: float, rated_w: float, peak_eff: float) -> float:
    """Part-load efficiency curve for a central AC/DC rectifier (drops at very light load)."""
    if load_w <= 0.0:
        return peak_eff
    ratio = min(1.0, max(0.02, load_w / max(1.0, rated_w)))
    # Smooth part-load penalty at < 15% load
    penalty = 0.06 * ((1.0 - ratio) ** 3)
    return max(0.75, min(0.99, peak_eff - penalty))


def evaluate_timestep(loads: LoadBreakdown, arch: ArchitectureConfig) -> DistributionResult:
    """Computes source power, cable losses, converter losses, and efficiency for one timestep."""
    p_load = loads.total_w
    if p_load <= 0.0:
        return DistributionResult(0.0, 0.0, arch.standby_loss_w, arch.standby_loss_w, 0.0)

    # 1. End-use converter stage (before load)
    p_in_light = loads.lighting_w / arch.lighting_conv_eff if loads.lighting_w > 0 else 0.0
    p_in_hvac = loads.hvac_w / arch.hvac_conv_eff if loads.hvac_w > 0 else 0.0
    p_in_app = loads.appliance_w / arch.appliance_conv_eff if loads.appliance_w > 0 else 0.0

    p_after_cable = p_in_light + p_in_hvac + p_in_app
    end_conv_loss = p_after_cable - p_load

    # 2. Cable Joule losses (round-trip loop resistance = 2 * R_per_m * L)
    r_loop = 2.0 * arch.cable_r_ohm_per_m * arch.cable_length_m
    pf = 1.0 if arch.is_dc else arch.power_factor
    current_a = p_after_cable / (arch.voltage_v * pf)
    p_cable_loss = (current_a ** 2) * r_loop

    p_before_cable = p_after_cable + p_cable_loss

    # 3. Optional central AC/DC rectifier (for grid-tied DC distribution)
    central_conv_loss = 0.0
    if arch.has_central_rectifier:
        eta_rect = central_converter_efficiency(
            p_before_cable, arch.central_rect_rated_w, arch.central_rect_peak_eff
        )
        p_before_rect = p_before_cable / eta_rect
        central_conv_loss = p_before_rect - p_before_cable
        p_source = p_before_rect + arch.standby_loss_w
    else:
        p_source = p_before_cable + arch.standby_loss_w

    total_conv_loss = end_conv_loss + central_conv_loss + arch.standby_loss_w
    eff_pct = (p_load / p_source) * 100.0 if p_source > 0 else 0.0

    return DistributionResult(
        p_load_w=p_load,
        p_cable_loss_w=p_cable_loss,
        p_converter_loss_w=total_conv_loss,
        p_source_w=p_source,
        efficiency_pct=eff_pct,
    )


def default_architectures() -> Dict[str, ArchitectureConfig]:
    """Standard comparison set using 2.5 mm^2 copper (0.00741 ohm/m) and 15 m average feeder."""
    return {
        "AC_230V": ArchitectureConfig(
            name="230V AC (Grid)",
            is_dc=False,
            voltage_v=230.0,
            power_factor=0.92,
            cable_length_m=15.0,
            cable_r_ohm_per_m=0.00741,
            has_central_rectifier=False,
            central_rect_rated_w=5000.0,
            central_rect_peak_eff=1.0,
            lighting_conv_eff=0.88,
            hvac_conv_eff=0.91,
            appliance_conv_eff=0.87,
            standby_loss_w=5.0,
        ),
        "DC_48V_Grid": ArchitectureConfig(
            name="48V DC (Grid Rectifier)",
            is_dc=True,
            voltage_v=48.0,
            power_factor=1.0,
            cable_length_m=15.0,
            cable_r_ohm_per_m=0.00741,
            has_central_rectifier=True,
            central_rect_rated_w=5000.0,
            central_rect_peak_eff=0.95,
            lighting_conv_eff=0.96,
            hvac_conv_eff=0.95,
            appliance_conv_eff=0.94,
            standby_loss_w=4.0,
        ),
        "DC_380V_Grid": ArchitectureConfig(
            name="380V DC (Grid Rectifier)",
            is_dc=True,
            voltage_v=380.0,
            power_factor=1.0,
            cable_length_m=15.0,
            cable_r_ohm_per_m=0.00741,
            has_central_rectifier=True,
            central_rect_rated_w=5000.0,
            central_rect_peak_eff=0.96,
            lighting_conv_eff=0.94,
            hvac_conv_eff=0.96,
            appliance_conv_eff=0.93,
            standby_loss_w=4.0,
        ),
        "DC_48V_Microgrid": ArchitectureConfig(
            name="48V DC (Local PV/DC Bus)",
            is_dc=True,
            voltage_v=48.0,
            power_factor=1.0,
            cable_length_m=15.0,
            cable_r_ohm_per_m=0.00741,
            has_central_rectifier=False,
            central_rect_rated_w=5000.0,
            central_rect_peak_eff=1.0,
            lighting_conv_eff=0.96,
            hvac_conv_eff=0.95,
            appliance_conv_eff=0.94,
            standby_loss_w=3.0,
        ),
    }


def simulate_profile(
    loads: List[LoadBreakdown], dt_hours: float, arch: ArchitectureConfig
) -> Dict[str, object]:
    """Integrates power and losses over a sequence of timesteps."""
    p_load_list, p_cable_list, p_conv_list, p_src_list, eff_list = [], [], [], [], []
    e_load_kwh = 0.0
    e_cable_kwh = 0.0
    e_conv_kwh = 0.0
    e_src_kwh = 0.0

    for l in loads:
        res = evaluate_timestep(l, arch)
        p_load_list.append(res.p_load_w)
        p_cable_list.append(res.p_cable_loss_w)
        p_conv_list.append(res.p_converter_loss_w)
        p_src_list.append(res.p_source_w)
        eff_list.append(res.efficiency_pct)

        e_load_kwh += res.p_load_w * dt_hours / 1000.0
        e_cable_kwh += res.p_cable_loss_w * dt_hours / 1000.0
        e_conv_kwh += res.p_converter_loss_w * dt_hours / 1000.0
        e_src_kwh += res.p_source_w * dt_hours / 1000.0

    overall_eff = (e_load_kwh / e_src_kwh) * 100.0 if e_src_kwh > 0 else 0.0
    return {
        "name": arch.name,
        "p_load_w": p_load_list,
        "p_cable_loss_w": p_cable_list,
        "p_converter_loss_w": p_conv_list,
        "p_source_w": p_src_list,
        "efficiency_pct": eff_list,
        "e_load_kwh": e_load_kwh,
        "e_cable_kwh": e_cable_kwh,
        "e_converter_kwh": e_conv_kwh,
        "e_source_kwh": e_src_kwh,
        "overall_efficiency_pct": overall_eff,
    }
