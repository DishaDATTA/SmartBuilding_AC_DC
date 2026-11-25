"""
Generates the 5-slide 'My Final Year Project in 180s' mid-term defense PowerPoint (.pptx)
aligned with the supervisor's instruction: focus on Sweet Home 3D platform-wide sensors/actuators,
manual actuator control, and real-time per-appliance power metering for an energy-constrained system.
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
LIGHT_BG = RGBColor(0xF8, 0xFA, 0xFC)
BORDER = RGBColor(0xCB, 0xD5, 0xE1)


def add_esisar_header(slide, title_text, subtitle_text, page_num):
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


def add_bullets(slide, left, top, width, height, items, font_size=17.5, numbered=False, bg_color=None, box_title=None):
    if bg_color is not None:
        box = slide.shapes.add_shape(1, Inches(left), Inches(top), Inches(width), Inches(height))
        box.fill.solid()
        box.fill.fore_color.rgb = bg_color
        box.line.color.rgb = BORDER
        pad = 0.2
    else:
        pad = 0.0

    tb = slide.shapes.add_textbox(
        Inches(left + pad), Inches(top + pad), Inches(width - 2 * pad), Inches(height - 2 * pad)
    )
    tf = tb.text_frame
    tf.word_wrap = True
    first = True

    if box_title:
        tp = tf.paragraphs[0]
        tp.text = box_title
        tp.font.name = "Calibri"
        tp.font.size = Pt(font_size + 1)
        tp.font.bold = True
        tp.font.color.rgb = ESISAR_BLUE
        tp.space_after = Pt(8)
        first = False

    for idx, (bold_prefix, rest) in enumerate(items):
        p = tf.paragraphs[0] if first else tf.add_paragraph()
        first = False
        p.space_after = Pt(10)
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

    # SLIDE 1: Title Slide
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
    p2.text = "Proposal #30 — Smart Building Appliance Metering & Control in Sweet Home 3D (Path to TRL 3)"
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

    # SLIDE 2: Objectives & Bigger Picture
    s2 = prs.slides.add_slide(blank)
    add_esisar_header(
        s2,
        "Objectives & Bigger Picture",
        "Managing an energy-constrained system: choosing where to invest limited power",
        2,
    )
    add_bullets(s2, 0.75, 1.5, 6.4, 5.2, [
        ("Energy-constrained problem: ", "Under a limited power or DC source, users must decide which appliances and applications to run, dim, or turn off."),
        ("Current priority (Sweet Home 3D): ", "Build a general, platform-wide simulation where users freely place or remove sensors and actuators in any building."),
        ("Real-time control & metering: ", "Manually dim lights, control actuators, and track actual power usage (W / kWh) for every individual appliance."),
        ("Long-term goal (TRL 3): ", "Feed these real appliance load profiles into future DC distribution & 1000BASE-T1 SPE + PoDL hardware integration."),
    ], font_size=17)
    add_bullets(s2, 7.45, 1.65, 5.1, 4.1, [
        ("Sensors: ", "Light (Lux), Temperature (°C), Humidity (% RH), Occupancy PIR, Power Meter"),
        ("Actuators: ", "Smart LED, Smart HVAC Split Unit, Motorized Blinds, Smart Plug, SPE + PoDL Node"),
        ("User Benefit: ", "Immediate visibility of total & per-device power draw to guide energy-budget decisions."),
    ], font_size=15, bg_color=LIGHT_BG, box_title="Platform Capabilities")

    # SLIDE 3: Deliverables
    s3 = prs.slides.add_slide(blank)
    add_esisar_header(
        s3,
        "Deliverables",
        "Building the Sweet Home 3D metering foundation first, then hardware validation",
        3,
    )
    add_bullets(s3, 0.75, 1.5, 11.8, 5.2, [
        ("1. Platform-Wide Device Library (.sh3f) — Done: ", "Custom Smart Sensors & Smart Actuators catalog usable in any Sweet Home 3D project (drag, drop, move, remove freely)."),
        ("2. Live Monitoring & Control Plugin (.sh3p) — Done / Refining: ", "Real-time sensor dashboard, live power meter, manual actuator control, historical graph, and CSV/PNG export."),
        ("3. Per-Appliance Power & Dimming View — In Progress: ", "Fine-grained tracking of each individual appliance's consumption to support limited-power allocation decisions."),
        ("4. SPE + PoDL Hardware Integration (TRL 3) — Final Phase: ", "Connect metered appliance profiles to the two LCIS 1000BASE-T1 SPE evaluation kits (Raspberry Pi / Zephyr RTOS)."),
    ], font_size=17.5)

    # SLIDE 4: Methodology
    s4 = prs.slides.add_slide(blank)
    add_esisar_header(
        s4,
        "Methodology",
        "From free 3D device placement to per-appliance metering & future SPE/PoDL",
        4,
    )
    add_bullets(s4, 0.75, 1.5, 6.1, 5.2, [
        ("Place devices freely in 3D: ", "Drag & drop sensors and actuators from the Sweet Home 3D catalog into any building model."),
        ("Simulate & control actuators: ", "Adjust environmental conditions and manually control/dim lights, HVAC, and plugs."),
        ("Meter per-appliance usage: ", "Track real-time Watts & kWh per device and overall building power draw."),
        ("Guide power allocation: ", "Identify high-load appliances under a constrained energy budget and export CSV profiles."),
        ("Prepare for hardware (Jan): ", "Map metered loads onto the 1000BASE-T1 SPE + PoDL bench for TRL 3 validation."),
    ], font_size=16.5, numbered=True)
    s4.shapes.add_picture(os.path.join(PLOTS, "05_total_load_vs_time.png"), Inches(7.1), Inches(1.6), width=Inches(5.5))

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
