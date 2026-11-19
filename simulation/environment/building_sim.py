"""
Python mirror of the 5-room Smart Building environmental & sensor physics engine.
Used for automated validation tests (Phase 8) and 24-hour scenario generation (Phase 9).
"""

import math
from dataclasses import dataclass, field
from typing import List


RHO_AIR = 1.20
CP_AIR = 1005.0
U_EXT_WALL = 0.35
U_WINDOW = 1.80
ACH_CLOSED = 0.40
ACH_OPEN = 4.50
HVAC_COP = 3.0
HVAC_MAX_ELEC_W = 1200.0


@dataclass
class WindowSpec:
    name: str
    area_m2: float
    orientation: str
    dist_to_sensor_m: float = 1.5
    open: bool = False
    blinds_closed: bool = False
    glazing_transmittance: float = 0.72
    shgc: float = 0.60


@dataclass
class RoomModel:
    name: str
    area_m2: float
    volume_m3: float
    ext_wall_area_m2: float
    windows: List[WindowSpec] = field(default_factory=list)
    lighting_rated_w: float = 12.0
    appliance_rated_w: float = 0.0
    indoor_temp_c: float = 21.0
    indoor_rh_pct: float = 50.0
    indoor_lux: float = 0.0
    occupied: bool = False
    auto_lighting: bool = True
    lux_threshold: float = 300.0
    lights_on: bool = False
    hvac_on: bool = False
    hvac_setpoint_c: float = 21.5
    appliances_on: bool = False
    lighting_power_w: float = 0.0
    hvac_power_w: float = 0.0
    appliance_power_w: float = 0.0

    @property
    def total_power_w(self) -> float:
        return self.lighting_power_w + self.hvac_power_w + self.appliance_power_w


def outdoor_lux_for_hour(hour: float) -> float:
    if hour < 6.0 or hour > 19.0:
        return 2.0
    phase = math.sin(math.pi * (hour - 6.0) / 13.0)
    return 2.0 + 65000.0 * (max(0.0, phase) ** 1.3)


def orientation_factor(orientation: str, hour: float) -> float:
    o = (orientation or "").upper()
    if o == "S":
        return 0.75
    if o == "E":
        return 0.70 if hour < 13.0 else 0.25
    if o == "W":
        return 0.70 if hour >= 12.0 else 0.25
    return 0.22


def compute_daylight_lux(room: RoomModel, out_lux: float, hour: float) -> float:
    daylight = 0.0
    for w in room.windows:
        f_orient = orientation_factor(w.orientation, hour)
        blind_factor = 0.15 if w.blinds_closed else 1.0
        tau_eff = w.glazing_transmittance * blind_factor
        area_ratio = w.area_m2 / max(1.0, room.area_m2)
        dist_atten = 1.0 / (1.0 + 0.28 * (w.dist_to_sensor_m ** 2))
        daylight += out_lux * f_orient * tau_eff * area_ratio * 0.45 * dist_atten
    return daylight


def sat_vapor_pressure_pa(temp_c: float) -> float:
    return 610.78 * math.exp((17.27 * temp_c) / (temp_c + 237.3))


def rh_to_abs_hum_gm3(rh_pct: float, temp_c: float) -> float:
    pv = (rh_pct / 100.0) * sat_vapor_pressure_pa(temp_c)
    return (2.16679 * pv) / (temp_c + 273.15)


def abs_hum_gm3_to_rh(abs_hum: float, temp_c: float) -> float:
    pv = (abs_hum * (temp_c + 273.15)) / 2.16679
    return 100.0 * pv / sat_vapor_pressure_pa(temp_c)


def step_room(room: RoomModel, dt_sec: float, hour: float, out_temp_c: float,
              out_rh_pct: float, out_lux_override: float = None) -> None:
    out_lux = out_lux_override if out_lux_override is not None else outdoor_lux_for_hour(hour)
    daylight_lux = compute_daylight_lux(room, out_lux, hour)

    if room.auto_lighting:
        if room.occupied and daylight_lux < room.lux_threshold:
            room.lights_on = True
        elif not room.occupied or daylight_lux >= room.lux_threshold + 50.0:
            room.lights_on = False

    room.lighting_power_w = room.lighting_rated_w if room.lights_on else 0.0
    art_lux = (room.lighting_power_w * 95.0 * 0.65) / max(1.0, room.area_m2)
    room.indoor_lux = daylight_lux + art_lux

    room.appliance_power_w = room.appliance_rated_w if room.appliances_on else 0.0

    q_hvac = 0.0
    p_hvac = 0.0
    if room.hvac_on:
        err = room.hvac_setpoint_c - room.indoor_temp_c
        if abs(err) > 0.2:
            max_th = HVAC_MAX_ELEC_W * HVAC_COP
            q_hvac = max(-max_th, min(max_th, err * 400.0))
            p_hvac = abs(q_hvac) / HVAC_COP
    room.hvac_power_w = p_hvac

    # Effective thermal mass (air + interior walls/floor/furniture)
    c_room = RHO_AIR * CP_AIR * room.volume_m3 * 15.0
    q_solar = 0.0
    win_area = 0.0
    ghi = out_lux / 110.0
    for w in room.windows:
        win_area += w.area_m2
        bf = 0.25 if w.blinds_closed else 1.0
        q_solar += w.area_m2 * w.shgc * bf * ghi * orientation_factor(w.orientation, hour)

    q_int = (100.0 if room.occupied else 0.0) + 0.8 * room.lighting_power_w + 0.9 * room.appliance_power_w
    ach = ACH_OPEN if any(w.open for w in room.windows) else ACH_CLOSED
    v_dot = (ach * room.volume_m3) / 3600.0
    q_vent = RHO_AIR * CP_AIR * v_dot * (out_temp_c - room.indoor_temp_c)
    ua = U_EXT_WALL * room.ext_wall_area_m2 + U_WINDOW * win_area
    q_loss = ua * (room.indoor_temp_c - out_temp_c)

    prev_t = room.indoor_temp_c
    room.indoor_temp_c += ((q_solar + q_int + q_hvac + q_vent - q_loss) / c_room) * dt_sec

    abs_in = rh_to_abs_hum_gm3(room.indoor_rh_pct, prev_t)
    abs_out = rh_to_abs_hum_gm3(out_rh_pct, out_temp_c)
    moist_gs = (55.0 / 3600.0) if room.occupied else 0.0
    if "bath" in room.name.lower() and room.occupied:
        moist_gs += 180.0 / 3600.0
    new_abs = max(0.5, abs_in + ((v_dot * (abs_out - abs_in) + moist_gs) / room.volume_m3) * dt_sec)
    room.indoor_rh_pct = max(5.0, min(99.0, abs_hum_gm3_to_rh(new_abs, room.indoor_temp_c)))
