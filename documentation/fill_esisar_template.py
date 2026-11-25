"""
Populates the official ESISAR template ('PPT NOUVEAU FORMAT.pptx') with our 5-slide
'My Final Year Project in 180s' mid-term defense content, preserving the exact
template branding, backgrounds, and typography.
"""

import copy
import os
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

TEMPLATE_PATH = r"C:\Users\KIIT\Downloads\PPT NOUVEAU FORMAT.pptx"
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PLOTS = os.path.join(ROOT, "plots")
OUT_PPTX = os.path.join(ROOT, "documentation", "Midterm_180s_Pitch_ESISAR.pptx")


def duplicate_slide(prs, source_slide):
    new_slide = prs.slides.add_slide(source_slide.slide_layout)
    for shape in list(new_slide.shapes):
        sp = shape._element
        sp.getparent().remove(sp)
    for shape in source_slide.shapes:
        el = copy.deepcopy(shape._element)
        new_slide.shapes._spTree.insert_element_before(el, "p:extLst")
    return new_slide


def set_two_line_shape(shape, line1, line2):
    tf = shape.text_frame
    p0 = tf.paragraphs[0]
    if p0.runs:
        p0.runs[0].text = line1
        for r in p0.runs[1:]:
            r.text = ""
    else:
        p0.text = line1

    if len(tf.paragraphs) > 1:
        p1 = tf.paragraphs[1]
        if p1.runs:
            p1.runs[0].text = line2
            for r in p1.runs[1:]:
                r.text = ""
        else:
            p1.text = line2


def fill_content_box(shape, items, left=0.76, top=1.40, width=11.85, height=5.4, font_size=17, numbered=False):
    shape.left = Inches(left)
    shape.top = Inches(top)
    shape.width = Inches(width)
    shape.height = Inches(height)
    tf = shape.text_frame
    tf.clear()
    tf.word_wrap = True

    for idx, (bold_prefix, rest) in enumerate(items):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.space_after = Pt(10)
        prefix_sym = f"{idx + 1}. " if numbered else "• "

        r1 = p.add_run()
        r1.text = prefix_sym + bold_prefix
        r1.font.size = Pt(font_size)
        r1.font.bold = bool(bold_prefix)

        if rest:
            r2 = p.add_run()
            r2.text = rest
            r2.font.size = Pt(font_size)


def main():
    prs = Presentation(TEMPLATE_PATH)

    # Slide 0: Title Slide (existing slide 0)
    s0 = prs.slides[0]
    for sh in s0.shapes:
        if sh.name == "ZoneTexte 4":
            set_two_line_shape(
                sh,
                "Proposal #30 — AC vs. DC Distribution Efficiency: The Next Choice",
                "Smart Building Appliance Metering & Control in Sweet Home 3D (Path to TRL 3)\n"
                "Team: Disha, [Teammate Names]  |  Supervisors: D. Genon-Catalot, K. Hafsi, S. Chollet, E. Francois",
            )
        elif sh.name == "ZoneTexte 5":
            tf = sh.text_frame
            if tf.paragraphs[0].runs:
                tf.paragraphs[0].runs[0].text = "26 November 2026"
            else:
                tf.paragraphs[0].text = "26 November 2026"

    # Duplicate Slide 1 three times so we have Slides 1, 2, 3, 4 (total 5 slides)
    s_template = prs.slides[1]
    s2 = duplicate_slide(prs, s_template)
    s3 = duplicate_slide(prs, s_template)
    s4 = duplicate_slide(prs, s_template)

    # Slide 1 (Index 1): Objectives & Bigger Picture
    for sh in s_template.shapes:
        if sh.name == "Titre 1":
            set_two_line_shape(sh, "Objectives & Bigger Picture", "Managing an energy-constrained system: choosing where to invest limited power")
        elif sh.name == "Espace réservé du contenu 2":
            fill_content_box(sh, [
                ("Energy-constrained problem: ", "Under a limited power or DC source, users must decide which appliances and applications to run, dim, or turn off."),
                ("Current priority (Sweet Home 3D): ", "Build a platform-wide application where users freely place or remove sensors and actuators in any building model."),
                ("Real-time control & metering: ", "Manually dim lights, control actuators, and monitor actual power usage (W / kWh) for every individual appliance."),
                ("Long-term goal (TRL 3): ", "Connect these real appliance load profiles to future DC distribution & 1000BASE-T1 SPE + PoDL hardware integration."),
            ], width=11.8, font_size=18)

    # Slide 2 (Index 2): Deliverables
    for sh in s2.shapes:
        if sh.name == "Titre 1":
            set_two_line_shape(sh, "Deliverables", "Building the Sweet Home 3D metering foundation first, then hardware validation")
        elif sh.name == "Espace réservé du contenu 2":
            fill_content_box(sh, [
                ("Platform-Wide Device Library (.sh3f) — Done: ", "Custom Smart Sensors & Smart Actuators catalog usable in any Sweet Home 3D building (drag, drop, move, remove freely)."),
                ("Live Monitoring & Control Plugin (.sh3p) — Done / Refining: ", "Real-time sensor dashboard, live power meter, manual actuator control, historical graph, and CSV/PNG export."),
                ("Per-Appliance Power & Dimming View — In Progress: ", "Fine-grained tracking of each appliance's consumption to support limited-power allocation decisions."),
                ("SPE + PoDL Hardware Bench (TRL 3) — Final Phase: ", "Connect metered profiles to the two LCIS 1000BASE-T1 SPE evaluation kits (Raspberry Pi / Zephyr RTOS)."),
            ], width=11.8, font_size=17.5)

    # Slide 3 (Index 3): Methodology + Load Profile Plot
    for sh in s3.shapes:
        if sh.name == "Titre 1":
            set_two_line_shape(sh, "Methodology", "From free 3D device placement to per-appliance metering & future SPE/PoDL")
        elif sh.name == "Espace réservé du contenu 2":
            fill_content_box(sh, [
                ("Place devices freely in 3D: ", "Drag & drop sensors and actuators from the Sweet Home 3D catalog into any building."),
                ("Simulate & control actuators: ", "Adjust environmental conditions and manually control/dim lights, HVAC, and plugs."),
                ("Meter per-appliance usage: ", "Track real-time Watts & kWh per device and total building power draw."),
                ("Guide power allocation: ", "Identify high-load appliances under a constrained energy budget and export CSV profiles."),
                ("Prepare for hardware (Jan): ", "Map metered loads onto the 1000BASE-T1 SPE + PoDL bench for TRL 3 validation."),
            ], left=0.76, top=1.45, width=6.1, height=5.3, font_size=16, numbered=True)
    s3.shapes.add_picture(os.path.join(PLOTS, "05_total_load_vs_time.png"), Inches(7.05), Inches(1.65), width=Inches(5.6))

    # Slide 4 (Index 4): Thank you
    for sh in s4.shapes:
        if sh.name == "Titre 1":
            set_two_line_shape(sh, "Thank you for your attention !", "Questions?")
        elif sh.name == "Espace réservé du contenu 2":
            fill_content_box(sh, [
                ("Summary: ", "Platform-wide Sweet Home 3D sensors/actuators & real-time metering are already working; next steps refine per-appliance dimming/budgeting and integrate the 1000BASE-T1 SPE + PoDL hardware."),
            ], top=2.6, width=11.8, height=2.5, font_size=19)

    prs.save(OUT_PPTX)
    print("Saved:", OUT_PPTX)


if __name__ == "__main__":
    main()
