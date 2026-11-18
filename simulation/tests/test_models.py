"""
Phase 8: Automated Software Testing and Validation Suite.
Covers Light, Temperature, Humidity, Occupancy, Power, and AC/DC Distribution models.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..")))

from energy.ac_dc_model import (
    ArchitectureConfig,
    LoadBreakdown,
    default_architectures,
    evaluate_timestep,
    simulate_profile,
)
from environment.building_sim import (
    RoomModel,
    WindowSpec,
    compute_daylight_lux,
    step_room,
)


def make_test_room(orientation="S") -> RoomModel:
    return RoomModel(
        name="Living Room",
        area_m2=25.5,
        volume_m3=66.3,
        ext_wall_area_m2=20.0,
        windows=[WindowSpec("Win1", area_m2=2.0, orientation=orientation, dist_to_sensor_m=1.5)],
        lighting_rated_w=24.0,
        appliance_rated_w=215.0,
    )


class TestLightSensor(unittest.TestCase):
    def test_dark_environment(self):
        r = make_test_room()
        r.auto_lighting = False
        r.lights_on = False
        step_room(r, 60.0, hour=2.0, out_temp_c=15.0, out_rh_pct=60.0, out_lux_override=0.0)
        self.assertAlmostEqual(r.indoor_lux, 0.0, places=3)

    def test_bright_vs_dim_outdoor(self):
        r = make_test_room()
        lux_dim = compute_daylight_lux(r, out_lux=5000.0, hour=12.0)
        lux_bright = compute_daylight_lux(r, out_lux=50000.0, hour=12.0)
        self.assertAlmostEqual(lux_bright / lux_dim, 10.0, places=4)

    def test_window_orientation_south_gt_north(self):
        r_s = make_test_room("S")
        r_n = make_test_room("N")
        self.assertGreater(compute_daylight_lux(r_s, 30000.0, 12.0), compute_daylight_lux(r_n, 30000.0, 12.0))

    def test_sensor_distance_attenuation(self):
        r_near = make_test_room("S")
        r_near.windows[0].dist_to_sensor_m = 0.5
        r_far = make_test_room("S")
        r_far.windows[0].dist_to_sensor_m = 4.0
        self.assertGreater(compute_daylight_lux(r_near, 30000.0, 12.0), compute_daylight_lux(r_far, 30000.0, 12.0))

    def test_artificial_lights_and_blinds_vs_window_open(self):
        r = make_test_room("S")
        r.auto_lighting = False
        r.lights_on = False
        step_room(r, 10.0, hour=12.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=20000.0)
        lux_closed = r.indoor_lux
        # Opening window should NOT change glass daylight transmittance
        r.windows[0].open = True
        step_room(r, 10.0, hour=12.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=20000.0)
        self.assertAlmostEqual(r.indoor_lux, lux_closed, places=4)
        # Closing blinds reduces daylight
        r.windows[0].blinds_closed = True
        step_room(r, 10.0, hour=12.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=20000.0)
        self.assertLess(r.indoor_lux, lux_closed)
        # Turning artificial lights on increases lux
        lux_blinds = r.indoor_lux
        r.lights_on = True
        step_room(r, 10.0, hour=12.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=20000.0)
        self.assertGreater(r.indoor_lux, lux_blinds)


class TestTemperatureSensor(unittest.TestCase):
    def test_constant_temperature_no_gains(self):
        r = make_test_room("N")
        r.auto_lighting = False
        r.indoor_temp_c = 20.0
        step_room(r, 300.0, hour=2.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=0.0)
        self.assertAlmostEqual(r.indoor_temp_c, 20.0, places=3)

    def test_window_open_cools_faster_than_closed(self):
        r_closed = make_test_room("N")
        r_open = make_test_room("N")
        r_closed.indoor_temp_c = 25.0
        r_open.indoor_temp_c = 25.0
        r_open.windows[0].open = True
        for _ in range(10):
            step_room(r_closed, 60.0, hour=22.0, out_temp_c=18.0, out_rh_pct=50.0, out_lux_override=0.0)
            step_room(r_open, 60.0, hour=22.0, out_temp_c=18.0, out_rh_pct=50.0, out_lux_override=0.0)
        self.assertLess(r_open.indoor_temp_c, r_closed.indoor_temp_c)

    def test_hvac_heating(self):
        r = make_test_room("N")
        r.indoor_temp_c = 16.0
        r.hvac_on = True
        r.hvac_setpoint_c = 21.5
        for _ in range(10):
            step_room(r, 60.0, hour=22.0, out_temp_c=10.0, out_rh_pct=50.0, out_lux_override=0.0)
        self.assertGreater(r.indoor_temp_c, 16.0)
        self.assertGreater(r.hvac_power_w, 0.0)

    def test_solar_heat_gain(self):
        r_dark = make_test_room("S")
        r_sun = make_test_room("S")
        r_dark.indoor_temp_c = 20.0
        r_sun.indoor_temp_c = 20.0
        step_room(r_dark, 600.0, hour=12.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=0.0)
        step_room(r_sun, 600.0, hour=12.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=60000.0)
        self.assertGreater(r_sun.indoor_temp_c, r_dark.indoor_temp_c)


class TestHumidityAndPower(unittest.TestCase):
    def test_humidity_rises_with_humid_outdoor_and_occupancy(self):
        r = make_test_room("N")
        r.indoor_rh_pct = 40.0
        r.occupied = True
        r.windows[0].open = True
        for _ in range(15):
            step_room(r, 60.0, hour=12.0, out_temp_c=21.0, out_rh_pct=85.0, out_lux_override=0.0)
        self.assertGreater(r.indoor_rh_pct, 40.0)

    def test_occupancy_auto_lighting_and_appliances(self):
        r = make_test_room("S")
        r.occupied = False
        r.auto_lighting = True
        step_room(r, 60.0, hour=21.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=2.0)
        self.assertEqual(r.lighting_power_w, 0.0)

        r.occupied = True
        step_room(r, 60.0, hour=21.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=2.0)
        self.assertEqual(r.lighting_power_w, 24.0)

        r.appliances_on = True
        step_room(r, 60.0, hour=21.0, out_temp_c=20.0, out_rh_pct=50.0, out_lux_override=2.0)
        self.assertEqual(r.total_power_w, 24.0 + 215.0)


class TestAcDcDistribution(unittest.TestCase):
    def test_analytical_cable_loss_and_efficiency(self):
        arch = ArchitectureConfig(
            name="TestDC", is_dc=True, voltage_v=100.0, power_factor=1.0,
            cable_length_m=10.0, cable_r_ohm_per_m=0.01,
            has_central_rectifier=False, central_rect_rated_w=1000.0, central_rect_peak_eff=1.0,
            lighting_conv_eff=1.0, hvac_conv_eff=1.0, appliance_conv_eff=1.0, standby_loss_w=0.0,
        )
        # P = 1000 W at 100 V => I = 10 A; R_loop = 2 * 0.01 * 10 = 0.2 ohm => P_cable = 100 * 0.2 = 20 W
        res = evaluate_timestep(LoadBreakdown(1000.0, 0.0, 0.0), arch)
        self.assertAlmostEqual(res.p_cable_loss_w, 20.0, places=6)
        self.assertAlmostEqual(res.p_source_w, 1020.0, places=6)
        self.assertAlmostEqual(res.efficiency_pct, (1000.0 / 1020.0) * 100.0, places=4)

    def test_higher_voltage_reduces_cable_losses(self):
        archs = default_architectures()
        load = LoadBreakdown(50.0, 1000.0, 300.0)
        res_48 = evaluate_timestep(load, archs["DC_48V_Grid"])
        res_380 = evaluate_timestep(load, archs["DC_380V_Grid"])
        self.assertGreater(res_48.p_cable_loss_w, res_380.p_cable_loss_w)
        self.assertGreater(res_380.efficiency_pct, res_48.efficiency_pct)

    def test_identical_load_profiles_across_architectures(self):
        archs = default_architectures()
        profile = [LoadBreakdown(40.0, 600.0, 200.0) for _ in range(24)]
        out_ac = simulate_profile(profile, 1.0, archs["AC_230V"])
        out_dc = simulate_profile(profile, 1.0, archs["DC_380V_Grid"])
        self.assertAlmostEqual(out_ac["e_load_kwh"], out_dc["e_load_kwh"], places=6)


if __name__ == "__main__":
    unittest.main(verbosity=2)
