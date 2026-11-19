"""
Phase 6 & Phase 9: Reproducible 24-Hour Smart Building Simulation, AC vs. DC Comparison,
CSV Export, and Generation of All 10 Required Plots.
"""

import csv
import math
import os
import sys
import tempfile

os.environ.setdefault("MPLCONFIGDIR", tempfile.gettempdir())

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

sys.path.insert(0, os.path.dirname(__file__))

from energy.ac_dc_model import LoadBreakdown, default_architectures, simulate_profile
from environment.building_sim import RoomModel, WindowSpec, outdoor_lux_for_hour, step_room


ROOT_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
RESULTS_DIR = os.path.join(ROOT_DIR, "simulation", "results")
PLOTS_DIR = os.path.join(ROOT_DIR, "plots")


def build_reference_apartment():
    return [
        RoomModel("Living Room", 25.5, 66.3, 19.0, [WindowSpec("Win_S1", 2.0, "S", 1.5), WindowSpec("Win_S2", 2.0, "S", 2.0)], 24.0, 150.0, appliances_on=True),
        RoomModel("Kitchen", 12.25, 31.85, 11.0, [WindowSpec("Win_E1", 1.8, "E", 1.5)], 18.0, 180.0, appliances_on=True),
        RoomModel("Bedroom 1", 14.0, 36.4, 12.0, [WindowSpec("Win_N1", 1.8, "N", 1.5)], 12.0, 50.0),
        RoomModel("Bedroom 2", 12.25, 31.85, 9.0, [WindowSpec("Win_N2", 1.8, "N", 1.5)], 12.0, 150.0),
        RoomModel("Bathroom", 7.5, 19.5, 8.0, [WindowSpec("Win_W1", 1.0, "W", 1.2)], 12.0, 0.0),
    ]


def run_24h_simulation(dt_min: int = 10):
    rooms = build_reference_apartment()
    steps = int((24 * 60) / dt_min)
    dt_sec = dt_min * 60.0

    time_h = []
    living_lux, living_temp, living_rh, living_occ = [], [], [], []
    total_light_w, total_hvac_w, total_app_w, total_load_w = [], [], [], []

    for i in range(steps):
        h = (i * dt_min) / 60.0
        # Realistic diurnal outdoor weather (temperate autumn day)
        out_t = 14.0 + 6.0 * math.sin(math.pi * (h - 9.0) / 12.0)
        out_rh = 65.0 - 15.0 * math.sin(math.pi * (h - 9.0) / 12.0)

        # Occupancy schedule
        at_home = (h < 8.0) or (h >= 17.5)
        rooms[0].occupied = (7.0 <= h < 8.5) or (17.5 <= h < 23.0)
        rooms[1].occupied = (7.0 <= h < 8.0) or (18.5 <= h < 20.0)
        rooms[2].occupied = (h < 7.5) or (h >= 22.0)
        rooms[3].occupied = (h < 7.5) or (18.0 <= h < 23.0)
        rooms[4].occupied = (7.0 <= h < 7.5) or (21.5 <= h < 22.0)

        # Window ventilation midday in Bedroom 1
        rooms[2].windows[0].open = (13.0 <= h < 14.0)

        for r in rooms:
            r.hvac_on = at_home
            r.appliances_on = (r.name == "Kitchen") or (at_home and r.name in ("Living Room", "Bedroom 2"))
            # Sub-step at 60 s for numerical stability of thermal/HVAC control
            substeps = max(1, int(dt_sec // 60))
            sub_dt = dt_sec / substeps
            for _ in range(substeps):
                step_room(r, sub_dt, h, out_t, out_rh)

        time_h.append(h)
        living_lux.append(rooms[0].indoor_lux)
        living_temp.append(rooms[0].indoor_temp_c)
        living_rh.append(rooms[0].indoor_rh_pct)
        living_occ.append(1 if rooms[0].occupied else 0)

        l_w = sum(r.lighting_power_w for r in rooms)
        h_w = sum(r.hvac_power_w for r in rooms)
        a_w = sum(r.appliance_power_w for r in rooms)
        total_light_w.append(l_w)
        total_hvac_w.append(h_w)
        total_app_w.append(a_w)
        total_load_w.append(l_w + h_w + a_w)

    return {
        "dt_hours": dt_min / 60.0,
        "time_h": time_h,
        "living_lux": living_lux,
        "living_temp": living_temp,
        "living_rh": living_rh,
        "living_occ": living_occ,
        "light_w": total_light_w,
        "hvac_w": total_hvac_w,
        "app_w": total_app_w,
        "total_load_w": total_load_w,
    }


def save_plot(fig, filename):
    os.makedirs(PLOTS_DIR, exist_ok=True)
    path = os.path.join(PLOTS_DIR, filename)
    fig.tight_layout()
    fig.savefig(path, dpi=150)
    plt.close(fig)


def main():
    os.makedirs(RESULTS_DIR, exist_ok=True)
    os.makedirs(PLOTS_DIR, exist_ok=True)

    sim = run_24h_simulation(dt_min=10)
    loads = [LoadBreakdown(l, h, a) for l, h, a in zip(sim["light_w"], sim["hvac_w"], sim["app_w"])]
    archs = default_architectures()
    dt_h = sim["dt_hours"]

    results = {k: simulate_profile(loads, dt_h, cfg) for k, cfg in archs.items()}

    # Save summary CSV
    summary_csv = os.path.join(RESULTS_DIR, "ac_dc_comparison.csv")
    with open(summary_csv, "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["Architecture", "Load_kWh", "Cable_Loss_kWh", "Converter_Loss_kWh", "Source_kWh", "Efficiency_pct", "Savings_vs_AC_pct"])
        ac_src = results["AC_230V"]["e_source_kwh"]
        for k, res in results.items():
            sav = ((ac_src - res["e_source_kwh"]) / ac_src) * 100.0
            w.writerow([
                res["name"],
                f"{res['e_load_kwh']:.4f}",
                f"{res['e_cable_kwh']:.4f}",
                f"{res['e_converter_kwh']:.4f}",
                f"{res['e_source_kwh']:.4f}",
                f"{res['overall_efficiency_pct']:.2f}",
                f"{sav:.2f}",
            ])

    t = sim["time_h"]

    # 1. Indoor illuminance vs time
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.plot(t, sim["living_lux"], color="#d97706", lw=2)
    ax.set(title="1. Living Room Indoor Illuminance vs. Time", xlabel="Time of Day (h)", ylabel="Illuminance (lux)")
    ax.grid(True, alpha=0.3)
    save_plot(fig, "01_illuminance_vs_time.png")

    # 2. Indoor temperature vs time
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.plot(t, sim["living_temp"], color="#dc2626", lw=2)
    ax.set(title="2. Living Room Indoor Temperature vs. Time", xlabel="Time of Day (h)", ylabel="Temperature (°C)")
    ax.grid(True, alpha=0.3)
    save_plot(fig, "02_temperature_vs_time.png")

    # 3. Relative humidity vs time
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.plot(t, sim["living_rh"], color="#2563eb", lw=2)
    ax.set(title="3. Living Room Relative Humidity vs. Time", xlabel="Time of Day (h)", ylabel="Relative Humidity (% RH)")
    ax.grid(True, alpha=0.3)
    save_plot(fig, "03_humidity_vs_time.png")

    # 4. Occupancy vs time
    fig, ax = plt.subplots(figsize=(8, 3.5))
    ax.step(t, sim["living_occ"], where="post", color="#16a34a", lw=2)
    ax.set(title="4. Living Room Occupancy vs. Time", xlabel="Time of Day (h)", ylabel="Occupied (0/1)", ylim=(-0.1, 1.2))
    ax.grid(True, alpha=0.3)
    save_plot(fig, "04_occupancy_vs_time.png")

    # 5. Total building electrical load vs time
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.plot(t, sim["total_load_w"], color="#111827", lw=2, label="Total Load")
    ax.plot(t, sim["hvac_w"], "--", color="#ef4444", label="HVAC")
    ax.plot(t, sim["app_w"], ":", color="#3b82f6", label="Appliances")
    ax.plot(t, sim["light_w"], "-.", color="#f59e0b", label="Lighting")
    ax.set(title="5. Total Building Electrical Load vs. Time", xlabel="Time of Day (h)", ylabel="Power (W)")
    ax.legend()
    ax.grid(True, alpha=0.3)
    save_plot(fig, "05_total_load_vs_time.png")

    # 6. AC distribution losses vs time
    ac_total_loss = [c + v for c, v in zip(results["AC_230V"]["p_cable_loss_w"], results["AC_230V"]["p_converter_loss_w"])]
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.plot(t, ac_total_loss, color="#b91c1c", lw=2, label="Total AC Losses")
    ax.plot(t, results["AC_230V"]["p_cable_loss_w"], "--", color="#f87171", label="AC Cable Losses")
    ax.set(title="6. 230V AC Distribution Losses vs. Time", xlabel="Time of Day (h)", ylabel="Loss Power (W)")
    ax.legend()
    ax.grid(True, alpha=0.3)
    save_plot(fig, "06_ac_losses_vs_time.png")

    # 7. DC distribution losses vs time
    fig, ax = plt.subplots(figsize=(8, 4))
    for k, color in [("DC_48V_Grid", "#7c3aed"), ("DC_380V_Grid", "#0891b2"), ("DC_48V_Microgrid", "#059669")]:
        loss = [c + v for c, v in zip(results[k]["p_cable_loss_w"], results[k]["p_converter_loss_w"])]
        ax.plot(t, loss, lw=2, color=color, label=results[k]["name"])
    ax.set(title="7. DC Distribution Losses vs. Time", xlabel="Time of Day (h)", ylabel="Loss Power (W)")
    ax.legend()
    ax.grid(True, alpha=0.3)
    save_plot(fig, "07_dc_losses_vs_time.png")

    # 8. AC vs DC cumulative energy consumption
    fig, ax = plt.subplots(figsize=(8, 4))
    for k, color in [("AC_230V", "#b91c1c"), ("DC_48V_Grid", "#7c3aed"), ("DC_380V_Grid", "#0891b2"), ("DC_48V_Microgrid", "#059669")]:
        cum = []
        acc = 0.0
        for p in results[k]["p_source_w"]:
            acc += p * dt_h / 1000.0
            cum.append(acc)
        ax.plot(t, cum, lw=2, color=color, label=results[k]["name"])
    ax.set(title="8. Cumulative Source Energy Consumption (AC vs. DC)", xlabel="Time of Day (h)", ylabel="Cumulative Energy (kWh)")
    ax.legend()
    ax.grid(True, alpha=0.3)
    save_plot(fig, "08_cumulative_energy_ac_vs_dc.png")

    # 9. Efficiency comparison bar chart
    names = [results[k]["name"] for k in archs]
    effs = [results[k]["overall_efficiency_pct"] for k in archs]
    fig, ax = plt.subplots(figsize=(8, 4))
    bars = ax.bar(names, effs, color=["#b91c1c", "#7c3aed", "#0891b2", "#059669"])
    ax.set(title="9. Overall Distribution Efficiency Comparison", ylabel="Efficiency (%)", ylim=(70, 100))
    for b, val in zip(bars, effs):
        ax.text(b.get_x() + b.get_width() / 2, val + 0.5, f"{val:.2f}%", ha="center", fontsize=9)
    plt.xticks(rotation=12, ha="right")
    ax.grid(True, axis="y", alpha=0.3)
    save_plot(fig, "09_efficiency_comparison.png")

    # 10. Energy savings under different cable lengths / scenarios
    lengths = [5.0, 15.0, 30.0, 50.0]
    sav_48, sav_380, sav_mg = [], [], []
    for L in lengths:
        a_set = default_architectures()
        mod = {k: type(v)(**{**v.__dict__, "cable_length_m": L}) for k, v in a_set.items()}
        r_ac = simulate_profile(loads, dt_h, mod["AC_230V"])["e_source_kwh"]
        sav_48.append(((r_ac - simulate_profile(loads, dt_h, mod["DC_48V_Grid"])["e_source_kwh"]) / r_ac) * 100.0)
        sav_380.append(((r_ac - simulate_profile(loads, dt_h, mod["DC_380V_Grid"])["e_source_kwh"]) / r_ac) * 100.0)
        sav_mg.append(((r_ac - simulate_profile(loads, dt_h, mod["DC_48V_Microgrid"])["e_source_kwh"]) / r_ac) * 100.0)

    fig, ax = plt.subplots(figsize=(8, 4))
    ax.plot(lengths, sav_48, "o-", color="#7c3aed", label="48V DC (Grid Rectifier)")
    ax.plot(lengths, sav_380, "s-", color="#0891b2", label="380V DC (Grid Rectifier)")
    ax.plot(lengths, sav_mg, "^-", color="#059669", label="48V DC (Local PV/DC Bus)")
    ax.axhline(0.0, color="black", lw=1, ls="--")
    ax.set(title="10. Energy Savings vs. 230V AC Across Cable Lengths", xlabel="Average Feeder Length (m)", ylabel="Energy Savings vs. AC (%)")
    ax.legend()
    ax.grid(True, alpha=0.3)
    save_plot(fig, "10_energy_savings_scenarios.png")

    print("Summary written to:", summary_csv)
    for k, res in results.items():
        print(f"  {res['name']:28s} | Load={res['e_load_kwh']:.3f} kWh | Src={res['e_source_kwh']:.3f} kWh | Eff={res['overall_efficiency_pct']:.2f}%")


if __name__ == "__main__":
    main()
