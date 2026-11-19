"""Generate a clean, natural 7-slide PowerPoint deck (.pptx) for the progress update."""

import os
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PLOTS = os.path.join(ROOT, "plots")
OUT_PPTX = os.path.join(ROOT, "documentation", "Progress_Update_Slides.pptx")

NAVY = RGBColor(0x1E, 0x3A, 0x5F)
DARK = RGBColor(0x1F, 0x29, 0x37)
MUTED = RGBColor(0x6B, 0x72, 0x80)
LIGHT_BG = RGBColor(0xF8, 0xFA, 0xFC)
BORDER = RGBColor(0xCB, 0xD5, 0xE1)
WARN_BG = RGBColor(0xFF, 0xFB, 0xEB)
GREEN_BG = RGBColor(0xF0, 0xFD, 0xF4)


def add_header(slide, title_text, subtitle_text, page_num):
    # Thin top accent bar
    bar = slide.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.333), Inches(0.08))
    bar.fill.solid()
    bar.fill.fore_color.rgb = NAVY
    bar.line.fill.background()

    tb = slide.shapes.add_textbox(Inches(0.65), Inches(0.28), Inches(12.0), Inches(0.9))
    tf = tb.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = title_text
    p.font.name = "Calibri"
    p.font.size = Pt(26)
    p.font.bold = True
    p.font.color.rgb = NAVY

    p2 = tf.add_paragraph()
    p2.text = subtitle_text
    p2.font.name = "Calibri"
    p2.font.size = Pt(13)
    p2.font.color.rgb = MUTED

    # Divider line
    line = slide.shapes.add_shape(1, Inches(0.65), Inches(1.18), Inches(12.03), Inches(0.02))
    line.fill.solid()
    line.fill.fore_color.rgb = BORDER
    line.line.fill.background()

    # Footer
    ft = slide.shapes.add_textbox(Inches(0.65), Inches(7.05), Inches(12.03), Inches(0.32))
    ft_tf = ft.text_frame
    fp = ft_tf.paragraphs[0]
    fp.text = f"AC vs. DC Distribution Efficiency — Progress Update          {page_num} / 7"
    fp.font.name = "Calibri"
    fp.font.size = Pt(11)
    fp.font.color.rgb = MUTED
    fp.alignment = PP_ALIGN.RIGHT


def add_bullets(slide, left, top, width, height, items, font_size=16, title=None, bg_color=None):
    if bg_color is not None:
        box = slide.shapes.add_shape(1, Inches(left), Inches(top), Inches(width), Inches(height))
        box.fill.solid()
        box.fill.fore_color.rgb = bg_color
        box.line.color.rgb = BORDER
        pad = 0.18
    else:
        pad = 0.0

    tb = slide.shapes.add_textbox(
        Inches(left + pad), Inches(top + pad), Inches(width - 2 * pad), Inches(height - 2 * pad)
    )
    tf = tb.text_frame
    tf.word_wrap = True
    first = True

    if title:
        p = tf.paragraphs[0]
        p.text = title
        p.font.name = "Calibri"
        p.font.size = Pt(font_size + 1)
        p.font.bold = True
        p.font.color.rgb = NAVY
        p.space_after = Pt(6)
        first = False

    for text in items:
        p = tf.paragraphs[0] if first else tf.add_paragraph()
        first = False
        p.text = "• " + text
        p.font.name = "Calibri"
        p.font.size = Pt(font_size)
        p.font.color.rgb = DARK
        p.space_after = Pt(7)


def main():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)
    blank = prs.slide_layouts[6]

    # SLIDE 1: Title
    s1 = prs.slides.add_slide(blank)
    bar = s1.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.333), Inches(0.14))
    bar.fill.solid()
    bar.fill.fore_color.rgb = NAVY
    bar.line.fill.background()

    tb = s1.shapes.add_textbox(Inches(0.9), Inches(1.9), Inches(11.5), Inches(2.0))
    tf = tb.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = "AC vs. DC Distribution Efficiency: The Next Choice"
    p.font.name = "Calibri"
    p.font.size = Pt(36)
    p.font.bold = True
    p.font.color.rgb = NAVY
    p.space_after = Pt(10)

    p2 = tf.add_paragraph()
    p2.text = "Progress Update — Smart Building Simulation & Path to SPE / PoDL (TRL 3)"
    p2.font.name = "Calibri"
    p2.font.size = Pt(20)
    p2.font.color.rgb = MUTED

    meta = s1.shapes.add_textbox(Inches(0.9), Inches(4.2), Inches(11.5), Inches(1.6))
    mtf = meta.text_frame
    mtf.word_wrap = True
    for line_txt in [
        "Disha — Master's Student, Embedded Systems Security (Grenoble INP – ESISAR)",
        "Supervisors: Dr. Denis Genon-Catalot, Karem Hafsi, Stephanie Chollet, Emmanuel Francois",
        "Date: November 19, 2026",
    ]:
        mp = mtf.paragraphs[0] if len(mtf.paragraphs[0].text) == 0 else mtf.add_paragraph()
        mp.text = line_txt
        mp.font.name = "Calibri"
        mp.font.size = Pt(15)
        mp.font.color.rgb = DARK
        mp.space_after = Pt(4)

    # SLIDE 2: Context & Problem
    s2 = prs.slides.add_slide(blank)
    add_header(s2, "Context & Research Problem", "Why revisit AC vs. DC inside smart buildings?", 2)
    add_bullets(s2, 0.65, 1.45, 5.8, 5.1, [
        "Modern buildings rely on DC-native loads (LEDs, inverter HVAC, IT) and DC sources (PV, batteries).",
        "Standard 230 V AC distribution forces repeated AC↔DC conversion stages.",
        "Literature (Gelani et al., Energies 2021; Schneider Electric 2025/26): DC can save energy, depending on voltage tier, cable losses, and part-load converter efficiency.",
        "Gap: 3D building tools lack electrical/sensor models; electrical models rarely use dynamic room & occupancy profiles.",
    ], font_size=16)
    add_bullets(s2, 6.85, 1.55, 5.8, 3.6, [
        "Part 1 (Software): Build a smart-building model in Sweet Home 3D with virtual sensors to generate dynamic load profiles and compare AC vs. DC fairly.",
        "Part 2 (Hardware, next): Validate a real DC + IP delivery layer using the 1000BASE-T1 SPE + PoDL eval kits at TRL 3.",
    ], font_size=15, title="Our Two-Part Approach", bg_color=LIGHT_BG)

    # SLIDE 3: Sweet Home 3D Plugin
    s3 = prs.slides.add_slide(blank)
    add_header(s3, "Work Done: Sweet Home 3D Model & Java Plugin", "Completed — Custom .sh3p plugin (SmartBuildingSim.sh3p)", 3)
    add_bullets(s3, 0.65, 1.45, 5.9, 5.2, [
        "Sweet Home 3D handles 3D geometry (Home, Room, Wall, HomeDoorOrWindow, HomeLight) but has no built-in physics or electrical engine.",
        "Built a 71.50 m² 5-room apartment (Living Room, Kitchen, 2 Bedrooms, Bathroom) with N/S/E/W windows, lights, and appliances.",
        "5 virtual sensor types per room (25 sensors total): Lux, Temperature (°C), Humidity (% RH), Occupancy (bool), and Power (W / kWh).",
        "Models daylight attenuation, thermal balance (C dT/dt), moisture balance, and occupancy-driven lighting.",
    ], font_size=15)
    add_bullets(s3, 6.85, 1.55, 5.8, 4.0, [
        "Extracts room areas, window orientations & lights directly from Sweet Home 3D.",
        "Interactive controls: time of day, outdoor weather, window open/close, blinds, occupancy, HVAC.",
        "3 repeatable scenario presets + live historical chart.",
        "Exports timestamped CSV load profiles for Python AC/DC analysis.",
    ], font_size=15, title="Live Swing Dashboard Features", bg_color=LIGHT_BG)

    # SLIDE 4: Dynamic Plots
    s4 = prs.slides.add_slide(blank)
    add_header(s4, "Dynamic Environmental & Load Simulation", "24-hour apartment run + 14/14 automated unit tests passing", 4)
    s4.shapes.add_picture(os.path.join(PLOTS, "02_temperature_vs_time.png"), Inches(0.65), Inches(1.45), width=Inches(5.8))
    s4.shapes.add_picture(os.path.join(PLOTS, "05_total_load_vs_time.png"), Inches(6.85), Inches(1.45), width=Inches(5.8))

    # SLIDE 5: AC vs DC Table & Plot
    s5 = prs.slides.add_slide(blank)
    add_header(s5, "Preliminary AC vs. DC Comparison (Python)", "Identical 24h load profile (13.697 kWh) evaluated across 4 architectures", 5)

    rows_data = [
        ["Architecture", "Source (kWh)", "Eff. (%)", "vs. AC"],
        ["230V AC (Grid, PF=0.92)", "15.719", "87.14%", "Baseline"],
        ["48V DC (Grid Rectifier)", "17.605", "77.80%", "-12.00%"],
        ["48V DC (Local PV Bus)", "16.177", "84.67%", "-2.91%"],
        ["380V DC (Grid Rectifier)", "15.839", "86.48%", "-0.76%"],
    ]
    tbl_shape = s5.shapes.add_table(len(rows_data), 4, Inches(0.65), Inches(1.45), Inches(5.8), Inches(2.2))
    tbl = tbl_shape.table
    for r_idx, row in enumerate(rows_data):
        for c_idx, val in enumerate(row):
            cell = tbl.cell(r_idx, c_idx)
            cell.text = val
            p = cell.text_frame.paragraphs[0]
            p.font.name = "Calibri"
            p.font.size = Pt(13)
            p.font.bold = (r_idx == 0 or r_idx == 4)
            p.font.color.rgb = NAVY if r_idx == 0 else DARK
            if r_idx == 0:
                cell.fill.solid()
                cell.fill.fore_color.rgb = LIGHT_BG
            elif r_idx == 4:
                cell.fill.solid()
                cell.fill.fore_color.rgb = GREEN_BG

    add_bullets(s5, 0.65, 3.85, 5.8, 2.8, [
        "Key takeaway: DC is not automatically better — it depends on voltage, load level, and converter sizing.",
        "At 48V DC, peak HVAC currents on 15 m / 2.5 mm² wiring cause noticeable I²R cable losses (77.80%).",
        "At 380V DC (86.48%), cable losses drop, but a 5 kW central rectifier running at light residential load offsets DC/DC gains.",
    ], font_size=13.5)
    s5.shapes.add_picture(os.path.join(PLOTS, "09_efficiency_comparison.png"), Inches(6.75), Inches(1.45), width=Inches(5.9))

    # SLIDE 6: Sensitivity & Limitations
    s6 = prs.slides.add_slide(blank)
    add_header(s6, "Sensitivity & Current Limitations", "What changes the AC vs. DC outcome, and what is still simplified", 6)
    s6.shapes.add_picture(os.path.join(PLOTS, "10_energy_savings_scenarios.png"), Inches(0.65), Inches(1.45), width=Inches(6.2))
    add_bullets(s6, 7.1, 1.5, 5.55, 2.4, [
        "Thermal & daylight equations are simplified lumped models (not yet calibrated against EnergyPlus / DIALux).",
        "Converter efficiency curves are analytical estimates; not yet backed by lab measurements.",
    ], font_size=14, title="Current Model Limits (Honest Check)", bg_color=LIGHT_BG)
    add_bullets(s6, 7.1, 4.15, 5.55, 1.8, [
        "14/14 automated Python unit tests passing (dark/bright lux, N vs. S, open-window cooling, analytical I²R).",
    ], font_size=14, title="Validation Completed", bg_color=LIGHT_BG)

    # SLIDE 7: Plan Going Forward
    s7 = prs.slides.add_slide(blank)
    add_header(s7, "Plan Going Forward & Questions for Discussion", "Connecting the Sweet Home 3D model to the SPE 1000BASE-T1 + PoDL hardware (TRL 3)", 7)
    add_bullets(s7, 0.65, 1.45, 5.9, 5.0, [
        "Step 3 (SPE + PoDL): Bring up the 2 LCIS 1000BASE-T1 eval kits (Raspberry Pi / Zephyr MCU). Establish single-pair Ethernet, then enable PoDL.",
        "Step 4 (Stress Tests): Test cable types/lengths, throughput, latency, packet loss, disconnections, and measure real V, I, and power losses.",
        "Step 5 (Integration): Feed measured SPE/PoDL losses back into our building model for the final TRL 3 proof of concept.",
    ], font_size=15, title="Next Steps (Lab Phase)")
    add_bullets(s7, 6.85, 1.55, 5.8, 4.5, [
        "Should we prioritize the SPE + PoDL hardware or split effort 50/50 with the Sweet Home 3D simulation?",
        "Which embedded platform should we start with (Raspberry Pi vs. Zephyr RTOS MCU)?",
        "How detailed should the virtual building simulation be?",
        "Which measurements are essential for the final TRL 3 evaluation?",
    ], font_size=14, title="Questions to Decide Together Today", bg_color=WARN_BG)

    prs.save(OUT_PPTX)
    print("Saved:", OUT_PPTX)


if __name__ == "__main__":
    main()
