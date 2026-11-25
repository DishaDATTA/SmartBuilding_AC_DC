"""
Generates the 5-slide 'My Final Year Project in 180s' mid-term defense PowerPoint (.pptx)
matching Group 13's clean template structure for Proposal #30.
"""

import os
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PLOTS = os.path.join(ROOT, "plots")
OUT_PPTX = os.path.join(ROOT, "documentation", "Midterm_180s_Pitch_Proposal30.pptx")

NAVY = RGBColor(0x1E, 0x3A, 0x5F)
DARK = RGBColor(0x1F, 0x29, 0x37)
MUTED = RGBColor(0x6B, 0x72, 0x80)
LIGHT_BG = RGBColor(0xF8, 0xFA, 0xFC)
BORDER = RGBColor(0xCB, 0xD5, 0xE1)


def add_header(slide, title_text, page_num):
    bar = slide.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.333), Inches(0.08))
    bar.fill.solid()
    bar.fill.fore_color.rgb = NAVY
    bar.line.fill.background()

    tb = slide.shapes.add_textbox(Inches(0.7), Inches(0.32), Inches(11.9), Inches(0.65))
    tf = tb.text_frame
    p = tf.paragraphs[0]
    p.text = title_text
    p.font.name = "Calibri"
    p.font.size = Pt(30)
    p.font.bold = True
    p.font.color.rgb = NAVY

    line = slide.shapes.add_shape(1, Inches(0.7), Inches(1.02), Inches(11.93), Inches(0.02))
    line.fill.solid()
    line.fill.fore_color.rgb = BORDER
    line.line.fill.background()

    ft = slide.shapes.add_textbox(Inches(0.7), Inches(7.05), Inches(11.93), Inches(0.3))
    fp = ft.text_frame.paragraphs[0]
    fp.text = f"Proposal #30 — AC vs. DC Distribution Efficiency          {page_num} / 5"
    fp.font.name = "Calibri"
    fp.font.size = Pt(11)
    fp.font.color.rgb = MUTED
    fp.alignment = PP_ALIGN.RIGHT


def add_bullets(slide, left, top, width, height, items, font_size=18, numbered=False):
    tb = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(width), Inches(height))
    tf = tb.text_frame
    tf.word_wrap = True
    for idx, (bold_prefix, rest) in enumerate(items):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.space_after = Pt(12)
        prefix_sym = f"{idx + 1}. " if numbered else "• "

        r1 = p.add_run()
        r1.text = prefix_sym + bold_prefix
        r1.font.name = "Calibri"
        r1.font.size = Pt(font_size)
        r1.font.bold = bool(bold_prefix)
        r1.font.color.rgb = NAVY if bold_prefix else DARK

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

    # SLIDE 1: Title Slide (matching Group 13)
    s1 = prs.slides.add_slide(blank)
    bar = s1.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.333), Inches(0.14))
    bar.fill.solid()
    bar.fill.fore_color.rgb = NAVY
    bar.line.fill.background()

    tb = s1.shapes.add_textbox(Inches(0.9), Inches(1.8), Inches(11.5), Inches(2.2))
    tf = tb.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = "Proposal #30 : AC vs. DC Distribution Efficiency: The Next Choice"
    p.font.name = "Calibri"
    p.font.size = Pt(34)
    p.font.bold = True
    p.font.color.rgb = NAVY
    p.space_after = Pt(14)

    p2 = tf.add_paragraph()
    p2.text = "My Final Year Project in 180s (TRL 3)"
    p2.font.name = "Calibri"
    p2.font.size = Pt(20)
    p2.font.color.rgb = MUTED

    meta = s1.shapes.add_textbox(Inches(0.9), Inches(4.2), Inches(11.5), Inches(2.0))
    mtf = meta.text_frame
    mtf.word_wrap = True
    for line_txt in [
        "Team: Disha, [Teammate Names]",
        "Academic Supervisors: Denis Genon-Catalot, Karem Hafsi, Stephanie Chollet",
        "Industrial Supervisor: Emmanuel Francois",
        "26th November 2026 — Grenoble INP – ESISAR",
    ]:
        mp = mtf.paragraphs[0] if len(mtf.paragraphs[0].text) == 0 else mtf.add_paragraph()
        mp.text = line_txt
        mp.font.name = "Calibri"
        mp.font.size = Pt(16)
        mp.font.color.rgb = DARK
        mp.space_after = Pt(6)

    # SLIDE 2: Objectives
    s2 = prs.slides.add_slide(blank)
    add_header(s2, "Objectives", 2)
    add_bullets(s2, 0.7, 1.35, 6.2, 5.4, [
        ("", "Evaluate whether DC distribution + IP connectivity outperforms traditional 230V AC in smart buildings."),
        ("", "Reduce unnecessary AC↔DC conversion losses for modern DC-native loads (LEDs, HVAC, IT) and renewables."),
        ("", "Assess 1000BASE-T1 Single Pair Ethernet (SPE) with Power over Data Line (PoDL) to carry both IP data and DC power over a single twisted pair."),
        ("", "Deliver a validated TRL 3 proof of concept combining building-level energy analysis with physical SPE + PoDL hardware tests."),
    ], font_size=18)
    s2.shapes.add_picture(os.path.join(PLOTS, "09_efficiency_comparison.png"), Inches(7.1), Inches(1.45), width=Inches(5.6))

    # SLIDE 3: Deliverables
    s3 = prs.slides.add_slide(blank)
    add_header(s3, "Deliverables", 3)
    add_bullets(s3, 0.7, 1.35, 11.9, 5.5, [
        ("Smart Building Virtual Testbed (Sweet Home 3D): ", "Platform-wide Smart Sensors & Smart Actuators catalog (.sh3f) + Java plugin (.sh3p) generating dynamic room load profiles (already built)."),
        ("AC vs. DC Efficiency Model (Python): ", "Fair comparison of 230V AC, 48V DC, and 380V DC architectures under identical load profiles, quantifying cable (I²R) and converter losses (already built)."),
        ("SPE + PoDL Hardware Bench (TRL 3): ", "Two 1000BASE-T1 SPE evaluation kits (LCIS) connected to Raspberry Pi (Linux) or MCU (Zephyr RTOS) nodes."),
        ("Network & Power Evaluation Report: ", "Measured throughput, latency, packet loss, disconnection recovery, and real DC power/loss characterization across cable types."),
    ], font_size=18)

    # SLIDE 4: Methodology
    s4 = prs.slides.add_slide(blank)
    add_header(s4, "Methodology", 4)
    add_bullets(s4, 0.7, 1.35, 6.2, 5.5, [
        ("Build virtual smart building: ", "Model rooms, sensors & actuators in Sweet Home 3D to generate dynamic 24h load profiles."),
        ("Simulate AC vs. DC losses: ", "Compare 230V AC, 48V DC, and 380V DC on identical loads (14/14 validation tests passing)."),
        ("Deploy SPE nodes: ", "Bring up Linux (RPi) / Zephyr RTOS on the 2 LCIS 1000BASE-T1 eval kits."),
        ("Add PoDL & stress-test: ", "Transmit DC power + IP data over one twisted pair; test cable lengths, packet loss, and disconnections."),
        ("Synthesize TRL 3 results: ", "Feed measured hardware losses back into the AC/DC model for final January validation."),
    ], font_size=16.5, numbered=True)
    s4.shapes.add_picture(os.path.join(PLOTS, "10_energy_savings_scenarios.png"), Inches(7.1), Inches(1.45), width=Inches(5.6))

    # SLIDE 5: Thank you (matching Group 13)
    s5 = prs.slides.add_slide(blank)
    bar5 = s5.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.333), Inches(0.14))
    bar5.fill.solid()
    bar5.fill.fore_color.rgb = NAVY
    bar5.line.fill.background()

    tb5 = s5.shapes.add_textbox(Inches(1.0), Inches(2.8), Inches(11.333), Inches(1.6))
    p5 = tb5.text_frame.paragraphs[0]
    p5.text = "Thank you for your attention !"
    p5.font.name = "Calibri"
    p5.font.size = Pt(40)
    p5.font.bold = True
    p5.font.color.rgb = NAVY
    p5.alignment = PP_ALIGN.CENTER

    p5_sub = tb5.text_frame.add_paragraph()
    p5_sub.text = "Questions?"
    p5_sub.font.name = "Calibri"
    p5_sub.font.size = Pt(22)
    p5_sub.font.color.rgb = MUTED
    p5_sub.alignment = PP_ALIGN.CENTER

    prs.save(OUT_PPTX)
    print("Saved:", OUT_PPTX)


if __name__ == "__main__":
    main()
