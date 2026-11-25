"""
Generates the 5-slide 'My Final Year Project in 180s' mid-term defense PowerPoint (.pptx)
matching the Grenoble INP - ESISAR slide layout and the energy-constrained smart-building framing.
"""

import os
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PLOTS = os.path.join(ROOT, "plots")
OUT_PPTX = os.path.join(ROOT, "documentation", "Midterm_180s_Pitch_Proposal30.pptx")

ESISAR_BLUE = RGBColor(0x00, 0x4B, 0x87)
ESISAR_LIGHT = RGBColor(0x00, 0x85, 0xCA)
DARK = RGBColor(0x1F, 0x29, 0x37)
MUTED = RGBColor(0x6B, 0x72, 0x80)
BORDER = RGBColor(0xCB, 0xD5, 0xE1)


def add_esisar_header(slide, title_text, subtitle_text, page_num):
    # Top ESISAR blue bar + thin light-blue accent
    bar1 = slide.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.333), Inches(0.10))
    bar1.fill.solid()
    bar1.fill.fore_color.rgb = ESISAR_BLUE
    bar1.line.fill.background()

    bar2 = slide.shapes.add_shape(1, Inches(0), Inches(0.10), Inches(13.333), Inches(0.04))
    bar2.fill.solid()
    bar2.fill.fore_color.rgb = ESISAR_LIGHT
    bar2.line.fill.background()

    tb = slide.shapes.add_textbox(Inches(0.75), Inches(0.32), Inches(11.8), Inches(0.95))
    tf = tb.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = title_text
    p.font.name = "Calibri"
    p.font.size = Pt(30)
    p.font.bold = True
    p.font.color.rgb = ESISAR_BLUE

    if subtitle_text:
        p2 = tf.add_paragraph()
        p2.text = subtitle_text
        p2.font.name = "Calibri"
        p2.font.size = Pt(15)
        p2.font.color.rgb = ESISAR_LIGHT

    line = slide.shapes.add_shape(1, Inches(0.75), Inches(1.28), Inches(11.83), Inches(0.015))
    line.fill.solid()
    line.fill.fore_color.rgb = BORDER
    line.line.fill.background()

    ft = slide.shapes.add_textbox(Inches(0.75), Inches(7.05), Inches(11.83), Inches(0.3))
    fp = ft.text_frame.paragraphs[0]
    fp.text = f"Grenoble INP – ESISAR  |  Proposal #30: AC vs. DC Distribution Efficiency          {page_num} / 5"
    fp.font.name = "Calibri"
    fp.font.size = Pt(11)
    fp.font.color.rgb = MUTED
    fp.alignment = PP_ALIGN.RIGHT


def add_bullets(slide, left, top, width, height, items, font_size=17.5, numbered=False):
    tb = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(width), Inches(height))
    tf = tb.text_frame
    tf.word_wrap = True
    for idx, (bold_prefix, rest) in enumerate(items):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.space_after = Pt(11)
        prefix_sym = f"{idx + 1}. " if numbered else "• "

        r1 = p.add_run()
        r1.text = prefix_sym + bold_prefix
        r1.font.name = "Calibri"
        r1.font.size = Pt(font_size)
        r1.font.bold = bool(bold_prefix)
        r1.font.color.rgb = ESISAR_BLUE if bold_prefix else DARK

        if rest:
            r2 = p.add_run()
            r2.text = rest
            r2.font.name = "Calibri"
            r2.font.size = Pt(font_size)
            r2.font.color.rgb = DARK


def main():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)
    blank = prs.slide_layouts[6]

    # SLIDE 1: Ligne de titre / Ligne de sous-titre / Date
    s1 = prs.slides.add_slide(blank)
    left_band = s1.shapes.add_shape(1, Inches(0), Inches(0), Inches(0.35), Inches(7.5))
    left_band.fill.solid()
    left_band.fill.fore_color.rgb = ESISAR_BLUE
    left_band.line.fill.background()

    tb = s1.shapes.add_textbox(Inches(1.1), Inches(2.0), Inches(11.2), Inches(2.4))
    tf = tb.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = "AC vs. DC Distribution Efficiency: The Next Choice"
    p.font.name = "Calibri"
    p.font.size = Pt(36)
    p.font.bold = True
    p.font.color.rgb = ESISAR_BLUE
    p.space_after = Pt(10)

    p2 = tf.add_paragraph()
    p2.text = "Proposal #30 — Energy-Constrained Smart Building Simulation & SPE/PoDL (TRL 3)"
    p2.font.name = "Calibri"
    p2.font.size = Pt(20)
    p2.font.color.rgb = ESISAR_LIGHT

    dt = s1.shapes.add_textbox(Inches(1.1), Inches(4.8), Inches(11.2), Inches(1.8))
    dtf = dt.text_frame
    dtf.word_wrap = True
    for txt in [
        "26 November 2026",
        "Team: Disha, [Teammate Names]",
        "Supervisors: Denis Genon-Catalot, Karem Hafsi, Stephanie Chollet, Emmanuel Francois",
    ]:
        dp = dtf.paragraphs[0] if len(dtf.paragraphs[0].text) == 0 else dtf.add_paragraph()
        dp.text = txt
        dp.font.name = "Calibri"
        dp.font.size = Pt(15)
        dp.font.color.rgb = DARK
        dp.space_after = Pt(5)

    # SLIDE 2: Objectives & The Bigger Picture
    s2 = prs.slides.add_slide(blank)
    add_esisar_header(
        s2,
        "Objectives & Bigger Picture",
        "Managing an energy-constrained system: choosing where to invest limited power",
        2,
    )
    add_bullets(s2, 0.75, 1.5, 6.2, 5.2, [
        ("Energy-constrained challenge: ", "Under a limited power budget (e.g., local DC/PV source), users must decide which building applications to run or dim."),
        ("Interactive Sweet Home 3D platform: ", "Freely place or remove sensors and actuators, control actuators (dim lights, toggle HVAC/plugs), and monitor real-time power metering."),
        ("Fair AC vs. DC comparison: ", "Evaluate 230V AC, 48V DC, and 380V DC on identical building loads to see where DC saves energy."),
        ("Hardware validation (TRL 3): ", "Test 1000BASE-T1 SPE + PoDL to deliver IP data and DC power over one twisted pair."),
    ], font_size=17)
    s2.shapes.add_picture(os.path.join(PLOTS, "09_efficiency_comparison.png"), Inches(7.15), Inches(1.6), width=Inches(5.45))

    # SLIDE 3: Deliverables
    s3 = prs.slides.add_slide(blank)
    add_esisar_header(
        s3,
        "Deliverables",
        "Software testbed + AC/DC model (completed) → SPE/PoDL hardware bench (next)",
        3,
    )
    add_bullets(s3, 0.75, 1.5, 11.8, 5.2, [
        ("1. Sweet Home 3D Device Library (.sh3f): ", "Platform-wide Smart Sensors & Smart Actuators catalog (Lux, Temp, Humidity, Occupancy, Power, Smart LED, HVAC, Blinds, Plug, SPE+PoDL) usable in any building."),
        ("2. Live Monitoring & Control Plugin (.sh3p): ", "Real-time sensor dashboard, manual actuator control, live power/energy meter, and CSV export."),
        ("3. AC vs. DC Efficiency Model (Python): ", "Quantifies I²R cable losses and converter losses across 230V AC, 48V DC, and 380V DC (14/14 unit tests passing)."),
        ("4. SPE + PoDL Hardware Bench (TRL 3): ", "Two LCIS 1000BASE-T1 eval kits (Raspberry Pi / Zephyr RTOS) tested for throughput, packet loss, disconnections, and real DC power losses."),
    ], font_size=17.5)

    # SLIDE 4: Methodology
    s4 = prs.slides.add_slide(blank)
    add_esisar_header(
        s4,
        "Methodology",
        "From virtual building metering to physical SPE + PoDL validation",
        4,
    )
    add_bullets(s4, 0.75, 1.5, 6.15, 5.2, [
        ("Place & control devices in 3D: ", "Users place/remove sensors & actuators in Sweet Home 3D and adjust loads to see real-time power usage."),
        ("Generate & compare load profiles: ", "Export dynamic building loads to compare 230V AC vs. 48V/380V DC efficiency."),
        ("Deploy SPE 1000BASE-T1 nodes: ", "Configure Linux (RPi) / Zephyr RTOS on the 2 LCIS eval kits."),
        ("Enable PoDL & stress-test: ", "Send DC power + IP data on one wire pair; measure packet loss, disconnects, and V/I losses."),
        ("Close the loop (TRL 3): ", "Feed real hardware losses back into the building model for final January validation."),
    ], font_size=16.5, numbered=True)
    s4.shapes.add_picture(os.path.join(PLOTS, "10_energy_savings_scenarios.png"), Inches(7.15), Inches(1.6), width=Inches(5.45))

    # SLIDE 5: Closing
    s5 = prs.slides.add_slide(blank)
    left_band5 = s5.shapes.add_shape(1, Inches(0), Inches(0), Inches(0.35), Inches(7.5))
    left_band5.fill.solid()
    left_band5.fill.fore_color.rgb = ESISAR_BLUE
    left_band5.line.fill.background()

    tb5 = s5.shapes.add_textbox(Inches(1.0), Inches(2.8), Inches(11.3), Inches(1.8))
    p5 = tb5.text_frame.paragraphs[0]
    p5.text = "Thank you for your attention !"
    p5.font.name = "Calibri"
    p5.font.size = Pt(40)
    p5.font.bold = True
    p5.font.color.rgb = ESISAR_BLUE
    p5.alignment = PP_ALIGN.CENTER

    p5_sub = tb5.text_frame.add_paragraph()
    p5_sub.text = "Questions?"
    p5_sub.font.name = "Calibri"
    p5_sub.font.size = Pt(22)
    p5_sub.font.color.rgb = ESISAR_LIGHT
    p5_sub.alignment = PP_ALIGN.CENTER

    prs.save(OUT_PPTX)
    print("Saved:", OUT_PPTX)


if __name__ == "__main__":
    main()
