"""
Builds the platform-wide Sweet Home 3D Furniture Library: SmartBuildingDevices.sh3f
Adds two permanent catalog categories to Sweet Home 3D:
  - Smart Sensors (Light, Temperature, Humidity, Occupancy PIR, Power Meter)
  - Smart Actuators (Smart LED, Smart HVAC Split Unit, Motorized Blind, Smart Plug, SPE+PoDL Node)
"""

import os
import zipfile
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.dirname(__file__))
STAGE_DIR = os.path.join(ROOT, "build", "sh3f_stage")
OUT_SH3F = os.path.join(ROOT, "build", "SmartBuildingDevices.sh3f")


def make_box_obj_mtl(name: str, w: float, d: float, h: float, rgb: tuple, accent_rgb: tuple):
    """Generates a clean 2-part 3D OBJ + MTL (main body + colored status bezel)."""
    r, g, b = [c / 255.0 for c in rgb]
    ar, ag, ab = [c / 255.0 for c in accent_rgb]
    mtl = (
        f"newmtl body\nKa 0.200 0.200 0.200\nKd {r:.3f} {g:.3f} {b:.3f}\nKs 0.100 0.100 0.100\nNs 10.0\nd 1.0\nillum 2\n\n"
        f"newmtl accent\nKa 0.200 0.200 0.200\nKd {ar:.3f} {ag:.3f} {ab:.3f}\nKs 0.300 0.300 0.300\nNs 30.0\nd 1.0\nillum 2\n"
    )

    def box_verts_faces(x0, y0, z0, x1, y1, z1, v_offset, n_offset, mat):
        verts = [
            f"v {x0:.3f} {y0:.3f} {z0:.3f}",
            f"v {x1:.3f} {y0:.3f} {z0:.3f}",
            f"v {x1:.3f} {y0:.3f} {z1:.3f}",
            f"v {x0:.3f} {y0:.3f} {z1:.3f}",
            f"v {x0:.3f} {y1:.3f} {z0:.3f}",
            f"v {x1:.3f} {y1:.3f} {z0:.3f}",
            f"v {x1:.3f} {y1:.3f} {z1:.3f}",
            f"v {x0:.3f} {y1:.3f} {z1:.3f}",
        ]
        normals = [
            "vn 0.0 -1.0 0.0",
            "vn 0.0 1.0 0.0",
            "vn 0.0 0.0 -1.0",
            "vn 0.0 0.0 1.0",
            "vn 1.0 0.0 0.0",
            "vn -1.0 0.0 0.0",
        ]
        i = v_offset
        n = n_offset
        faces = [
            f"g {mat}",
            f"usemtl {mat}",
            f"f {i+0}/1/{n+0} {i+1}/1/{n+0} {i+2}/1/{n+0}", f"f {i+0}/1/{n+0} {i+2}/1/{n+0} {i+3}/1/{n+0}",
            f"f {i+4}/1/{n+1} {i+7}/1/{n+1} {i+6}/1/{n+1}", f"f {i+4}/1/{n+1} {i+6}/1/{n+1} {i+5}/1/{n+1}",
            f"f {i+0}/1/{n+2} {i+4}/1/{n+2} {i+5}/1/{n+2}", f"f {i+0}/1/{n+2} {i+5}/1/{n+2} {i+1}/1/{n+2}",
            f"f {i+2}/1/{n+3} {i+6}/1/{n+3} {i+7}/1/{n+3}", f"f {i+2}/1/{n+3} {i+7}/1/{n+3} {i+3}/1/{n+3}",
            f"f {i+1}/1/{n+4} {i+5}/1/{n+4} {i+6}/1/{n+4}", f"f {i+1}/1/{n+4} {i+6}/1/{n+4} {i+2}/1/{n+4}",
            f"f {i+3}/1/{n+5} {i+7}/1/{n+5} {i+4}/1/{n+5}", f"f {i+3}/1/{n+5} {i+4}/1/{n+5} {i+0}/1/{n+5}",
        ]
        return verts, normals, faces

    hw, hd = w / 2.0, d / 2.0
    # Clean solid colored 3D box sitting directly on the floor/surface (0..h)
    v1, n1, f1 = box_verts_faces(-hw, 0.0, -hd, hw, h * 0.85, hd, 1, 1, "body")
    v2, n2, f2 = box_verts_faces(-hw * 0.92, h * 0.85, -hd * 0.92, hw * 0.92, h, hd * 0.92, 9, 7, "accent")

    obj = "\n".join([f"mtllib {name}.mtl", "vt 0.000 0.000"] + v1 + v2 + n1 + n2 + f1 + f2) + "\n"
    return obj, mtl


def make_icon_png(path: str, bg_rgb: tuple, badge_text: str):
    img = Image.new("RGBA", (64, 64), (255, 255, 255, 0))
    draw = ImageDraw.Draw(img)
    draw.rounded_rectangle([4, 4, 60, 60], radius=12, fill=bg_rgb, outline=(30, 41, 59), width=3)
    draw.rounded_rectangle([14, 14, 50, 50], radius=6, fill=(255, 255, 255, 230))
    # Simple centered badge text
    tw = len(badge_text) * 6
    draw.text((32 - tw // 2, 26), badge_text, fill=(15, 23, 42))
    img.save(path, "PNG")


DEVICES = [
    # Smart Sensors (solid colored 3D boxes clearly visible in 3D view)
    {
        "id": "esisar#sensor_lux",
        "name": "Light Sensor (Lux)",
        "category": "Smart Sensors",
        "w": 28.0, "d": 28.0, "h": 35.0, "elev": 0.0,
        "body": (245, 158, 11), "accent": (254, 240, 138), "badge": "LUX",
    },
    {
        "id": "esisar#sensor_temp",
        "name": "Temperature Sensor",
        "category": "Smart Sensors",
        "w": 26.0, "d": 26.0, "h": 115.0, "elev": 0.0,
        "body": (220, 38, 38), "accent": (254, 202, 202), "badge": "TMP",
    },
    {
        "id": "esisar#sensor_hum",
        "name": "Humidity Sensor",
        "category": "Smart Sensors",
        "w": 28.0, "d": 28.0, "h": 35.0, "elev": 0.0,
        "body": (37, 99, 235), "accent": (191, 219, 254), "badge": "RH%",
    },
    {
        "id": "esisar#sensor_occ",
        "name": "Occupancy PIR Sensor",
        "category": "Smart Sensors",
        "w": 28.0, "d": 28.0, "h": 35.0, "elev": 0.0,
        "body": (22, 163, 74), "accent": (187, 247, 208), "badge": "OCC",
    },
    {
        "id": "esisar#sensor_pwr",
        "name": "Power Meter Sensor",
        "category": "Smart Sensors",
        "w": 28.0, "d": 28.0, "h": 35.0, "elev": 0.0,
        "body": (124, 58, 237), "accent": (221, 214, 254), "badge": "PWR",
    },
    # Smart Actuators
    {
        "id": "esisar#act_led",
        "name": "Smart LED Actuator",
        "category": "Smart Actuators",
        "w": 32.0, "d": 32.0, "h": 8.0, "elev": 240.0,
        "body": (250, 204, 21), "accent": (255, 255, 255), "badge": "LED",
    },
    {
        "id": "esisar#act_hvac",
        "name": "Smart HVAC Split Unit",
        "category": "Smart Actuators",
        "w": 90.0, "d": 24.0, "h": 30.0, "elev": 205.0,
        "body": (14, 165, 233), "accent": (248, 250, 252), "badge": "HVAC",
    },
    {
        "id": "esisar#act_blind",
        "name": "Motorized Blind Actuator",
        "category": "Smart Actuators",
        "w": 24.0, "d": 14.0, "h": 16.0, "elev": 205.0,
        "body": (71, 85, 105), "accent": (203, 213, 225), "badge": "BLD",
    },
    {
        "id": "esisar#act_plug",
        "name": "Smart Plug Actuator",
        "category": "Smart Actuators",
        "w": 16.0, "d": 14.0, "h": 18.0, "elev": 40.0,
        "body": (13, 148, 136), "accent": (204, 251, 241), "badge": "PLG",
    },
    {
        "id": "esisar#act_spe",
        "name": "SPE + PoDL Node (1000BASE-T1)",
        "category": "Smart Actuators",
        "w": 24.0, "d": 18.0, "h": 12.0, "elev": 210.0,
        "body": (99, 102, 241), "accent": (30, 41, 59), "badge": "SPE",
    },
]


def main():
    os.makedirs(STAGE_DIR, exist_ok=True)
    models_dir = os.path.join(STAGE_DIR, "models")
    icons_dir = os.path.join(STAGE_DIR, "icons")
    os.makedirs(models_dir, exist_ok=True)
    os.makedirs(icons_dir, exist_ok=True)

    props = [
        "id=com.esisar.smartbuilding.devices",
        "name=Smart Building Sensors & Actuators",
        "version=1.0",
        "license=GNU GPL",
        "provider=Grenoble INP - ESISAR",
        "",
    ]

    for idx, dev in enumerate(DEVICES, start=1):
        key = dev["id"].split("#")[1]
        custom_obj = os.path.join(ROOT, "models", f"{key}.obj")
        custom_mtl = os.path.join(ROOT, "models", f"{key}.mtl")
        if os.path.exists(custom_obj) and os.path.exists(custom_mtl):
            with open(custom_obj, encoding="utf-8") as src:
                obj_txt = src.read()
            with open(custom_mtl, encoding="utf-8") as src:
                mtl_txt = src.read()
        else:
            obj_txt, mtl_txt = make_box_obj_mtl(key, dev["w"], dev["d"], dev["h"], dev["body"], dev["accent"])
        with open(os.path.join(models_dir, f"{key}.obj"), "w", encoding="utf-8") as f:
            f.write(obj_txt)
        with open(os.path.join(models_dir, f"{key}.mtl"), "w", encoding="utf-8") as f:
            f.write(mtl_txt)
        make_icon_png(os.path.join(icons_dir, f"{key}.png"), dev["accent"], dev["badge"])

        props.extend([
            f"id#{idx}={dev['id']}",
            f"name#{idx}={dev['name']}",
            f"category#{idx}={dev['category']}",
            f"icon#{idx}=/icons/{key}.png",
            f"model#{idx}=/models/{key}.obj",
            f"width#{idx}={dev['w']}",
            f"depth#{idx}={dev['d']}",
            f"height#{idx}={dev['h']}",
            f"elevation#{idx}={dev['elev']}",
            f"movable#{idx}=true",
            f"doorOrWindow#{idx}=false",
            f"backFaceShown#{idx}=true",
            "",
        ])

    with open(os.path.join(STAGE_DIR, "PluginFurnitureCatalog.properties"), "w", encoding="utf-8") as f:
        f.write("\n".join(props))

    if os.path.exists(OUT_SH3F):
        os.remove(OUT_SH3F)
    with zipfile.ZipFile(OUT_SH3F, "w", zipfile.ZIP_DEFLATED) as zf:
        for root_dir, _, files in os.walk(STAGE_DIR):
            for fname in files:
                full = os.path.join(root_dir, fname)
                rel = os.path.relpath(full, STAGE_DIR).replace("\\", "/")
                zf.write(full, rel)

    print(f"Built {OUT_SH3F} with {len(DEVICES)} sensors & actuators.")


if __name__ == "__main__":
    main()
