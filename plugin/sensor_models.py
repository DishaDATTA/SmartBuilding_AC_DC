"""Solid, device-specific OBJ/MTL models for the five Smart Building sensors."""
import math

class Mesh:
    def __init__(self):
        self.vertices = []
        self.faces = []  # material, indices, normal

    def polygon(self, pts, mat):
        a = [pts[1][i] - pts[0][i] for i in range(3)]
        b = [pts[2][i] - pts[0][i] for i in range(3)]
        n = (a[1]*b[2]-a[2]*b[1],
             a[2]*b[0]-a[0]*b[2],
             a[0]*b[1]-a[1]*b[0])
        ln = math.sqrt(sum(v*v for v in n)) or 1.0
        n = tuple(v/ln for v in n)
        start = len(self.vertices) + 1
        self.vertices.extend(pts)
        self.faces.append((mat, list(range(start, start+len(pts))), n))

    def bevel_box(self, cx, y0, y1, cz, w, d, bevel, mat):
        x, z = w/2, d/2
        b = min(bevel, x*0.45, z*0.45)
        ring = [(-x+b,-z),(x-b,-z),(x,-z+b),(x,z-b),
                (x-b,z),(-x+b,z),(-x,z-b),(-x,-z+b)]
        lo = [(cx+px,y0,cz+pz) for px,pz in ring]
        hi = [(cx+px,y1,cz+pz) for px,pz in ring]
        for i in range(8):
            j = (i+1) % 8
            self.polygon([lo[i],lo[j],hi[j],hi[i]],mat)
        self.polygon(list(reversed(lo)),mat)
        self.polygon(hi,mat)

    def cylinder_y(self, cx, y0, y1, cz, radius, mat, sides=24):
        ring0, ring1 = [], []
        for i in range(sides):
            ang = 2*math.pi*i/sides
            x, z = radius*math.cos(ang), radius*math.sin(ang)
            ring0.append((cx+x,y0,cz+z))
            ring1.append((cx+x,y1,cz+z))
        for i in range(sides):
            j = (i+1) % sides
            self.polygon([ring0[i],ring0[j],ring1[j],ring1[i]],mat)
        self.polygon(list(reversed(ring0)),mat)
        self.polygon(ring1,mat)

    def dome_y(self, cx, base_y, cz, radius, height, mat, sides=24, rings=5):
        # Solid faceted upper hemisphere-like dome, closed by a bottom cap.
        prev = []
        for r in range(rings+1):
            phi = (math.pi/2) * (r/rings)
            rr = radius*math.cos(phi)
            yy = base_y + height*math.sin(phi)
            current = []
            for i in range(sides):
                ang = 2*math.pi*i/sides
                current.append((cx+rr*math.cos(ang), yy, cz+rr*math.sin(ang)))
            if r == 0:
                prev = current
                continue
            for i in range(sides):
                j=(i+1)%sides
                self.polygon([prev[i],prev[j],current[j],current[i]],mat)
            prev=current
        self.polygon(list(reversed([
            (cx+radius*math.cos(2*math.pi*i/sides),base_y,
             cz+radius*math.sin(2*math.pi*i/sides)) for i in range(sides)
        ])),mat)

    def obj_mtl(self, name, materials):
        obj = [f"mtllib {name}.mtl", f"o {name}"]
        for x,y,z in self.vertices:
            obj.append(f"v {x:.5f} {y:.5f} {z:.5f}")
        for _,_,n in self.faces:
            obj.append(f"vn {n[0]:.6f} {n[1]:.6f} {n[2]:.6f}")
        active = None
        for ni,(mat,ids,_) in enumerate(self.faces,1):
            if mat != active:
                obj.extend([f"g {mat}",f"usemtl {mat}"])
                active=mat
            obj.append("f " + " ".join(f"{i}//{ni}" for i in ids))
        mtl=[]
        for name_, (kd,ks,ns) in materials.items():
            mtl += [f"newmtl {name_}", "Ka 0.18 0.18 0.18",
                    f"Kd {kd[0]:.4f} {kd[1]:.4f} {kd[2]:.4f}",
                    f"Ks {ks[0]:.4f} {ks[1]:.4f} {ks[2]:.4f}",
                    f"Ns {ns}", "d 1.0", "illum 2", ""]
        return "\n".join(obj)+"\n", "\n".join(mtl)

MAT = {
    "white": ((0.88,0.90,0.92),(0.12,0.12,0.12),28),
    "white2":((0.72,0.76,0.80),(0.10,0.10,0.10),22),
    "dark":  ((0.025,0.035,0.045),(0.20,0.20,0.20),45),
    "glass": ((0.12,0.22,0.27),(0.35,0.35,0.35),70),
    "metal": ((0.38,0.42,0.46),(0.25,0.25,0.25),35),
    "green": ((0.12,0.42,0.25),(0.12,0.12,0.12),24),
    "blue":  ((0.10,0.28,0.48),(0.15,0.15,0.15),28),
    "amber": ((0.82,0.52,0.08),(0.15,0.15,0.15),28),
    "red":   ((0.55,0.08,0.07),(0.15,0.15,0.15),28),
    "light_body":     ((0.94,0.95,0.97),(0.18,0.18,0.18),32),
    "light_trim":     ((0.88,0.90,0.93),(0.22,0.22,0.22),40),
    "light_diffuser": ((1.00,0.98,0.93),(0.35,0.35,0.35),60),
}


def make_light_obj_mtl(key, w, d, h):
    """Generates unified-color, low-profile ceiling light meshes (bottom diffuser faces -Y)."""
    m = Mesh()
    if key == "act_led":
        # Slim square ceiling LED panel (e.g. 50 x 50 x 3 cm)
        m.bevel_box(0, h * 0.25, h, 0, w, d, 0.8, "light_body")
        m.bevel_box(0, 0.0, h * 0.30, 0, w * 0.94, d * 0.94, 0.5, "light_trim")
        m.bevel_box(0, 0.0, h * 0.16, 0, w * 0.84, d * 0.84, 0.4, "light_diffuser")
    elif key == "act_led_spot":
        # Slim recessed circular LED downlight (e.g. 16 x 16 x 2.5 cm)
        r = min(w, d) * 0.5
        m.cylinder_y(0, h * 0.22, h, 0, r * 0.86, "light_body", 28)
        m.cylinder_y(0, 0.0, h * 0.26, 0, r, "light_trim", 28)
        m.cylinder_y(0, 0.0, h * 0.14, 0, r * 0.72, "light_diffuser", 28)
    elif key == "act_led_linear":
        # Slim linear architectural LED ceiling bar (e.g. 110 x 14 x 3.5 cm)
        m.bevel_box(0, h * 0.28, h, 0, w, d, 0.6, "light_body")
        m.bevel_box(0, 0.0, h * 0.32, 0, w * 0.97, d * 0.90, 0.4, "light_trim")
        m.bevel_box(0, 0.0, h * 0.16, 0, w * 0.92, d * 0.72, 0.3, "light_diffuser")
    elif key == "act_led_round":
        # Slim circular ceiling plafond (e.g. 36 x 36 x 4 cm)
        r = min(w, d) * 0.5
        m.cylinder_y(0, h * 0.45, h, 0, r * 0.96, "light_trim", 32)
        m.cylinder_y(0, h * 0.12, h * 0.50, 0, r, "light_body", 32)
        m.cylinder_y(0, 0.0, h * 0.18, 0, r * 0.90, "light_diffuser", 32)
    else:
        raise ValueError(f"Unknown light key: {key}")
    materials = {k: MAT[k] for k in ("light_body", "light_trim", "light_diffuser")}
    return m.obj_mtl(key, materials)

def make_sensor_obj_mtl(key, w, d, h):
    m = Mesh()
    # Front of each device faces -Z. All geometry stays inside catalogue dimensions.
    if key == "sensor_lux":
        # Slim pedestal, circular optical head and dark light aperture.
        m.bevel_box(0,0,h*0.55,0,w*0.34,d*0.34,1.0,"metal")
        m.cylinder_y(0,h*0.52,h*0.82,0,min(w,d)*0.46,"white",32)
        m.cylinder_y(0,h*0.82,h*0.90,0,min(w,d)*0.43,"white2",32)
        m.cylinder_y(0,h*0.90,h*0.94,0,min(w,d)*0.29,"dark",32)
        m.cylinder_y(0,h*0.94,h,0,min(w,d)*0.20,"glass",32)
        materials={k:MAT[k] for k in ("metal","white","white2","dark","glass")}
    elif key == "sensor_temp":
        # Wall-style thermostat body, inset-looking screen and tactile buttons.
        m.bevel_box(0,0,h,0,w*0.88,d*0.48,2.2,"white")
        m.bevel_box(0,h*0.72,h*0.88,-d*0.245,w*0.58,0.65,d*0.12,"white2")
        m.bevel_box(0,h*0.735,h*0.865,-d*0.275,w*0.48,0.35,d*0.07,"dark")
        m.bevel_box(-w*0.13,h*0.60,h*0.635,-d*0.255,w*0.12,0.7,d*0.045,"metal")
        m.bevel_box(w*0.13,h*0.60,h*0.635,-d*0.255,w*0.12,0.7,d*0.045,"metal")
        for yy in (h*0.18,h*0.22,h*0.26,h*0.30):
            m.bevel_box(0,yy,yy+1.0,-d*0.255,w*0.42,0.45,0.18,"white2")
        materials={k:MAT[k] for k in ("white","white2","dark","metal")}
    elif key == "sensor_hum":
        # Ventilated humidity transmitter with a small status window.
        m.bevel_box(0,0,h,0,w*0.90,d*0.72,2.0,"white")
        m.bevel_box(0,h*0.78,h*0.90,-d*0.365,w*0.45,0.5,d*0.08,"dark")
        for yy in (h*0.28,h*0.34,h*0.40,h*0.46,h*0.52,h*0.58):
            m.bevel_box(0,yy,yy+1.1,-d*0.375,w*0.58,0.45,0.18,"metal")
        m.bevel_box(-w*0.25,h*0.12,h*0.16,-d*0.36,w*0.12,0.5,0.15,"blue")
        materials={k:MAT[k] for k in ("white","dark","metal","blue")}
    elif key == "sensor_occ":
        # PIR wall/ceiling detector with a broad faceted Fresnel dome.
        m.bevel_box(0,0,h*0.55,0,w*0.78,d*0.78,2.0,"white")
        m.bevel_box(0,h*0.50,h*0.64,0,w*0.92,d*0.92,2.0,"white2")
        m.dome_y(0,h*0.64,0,min(w,d)*0.43,h*0.34,"glass",32,6)
        materials={k:MAT[k] for k in ("white","white2","glass")}
    elif key == "sensor_pwr":
        # Compact energy meter: enclosure, dark LCD and top/bottom terminal details.
        m.bevel_box(0,0,h,0,w*0.92,d*0.82,1.8,"white")
        m.bevel_box(0,h*0.63,h*0.84,-d*0.425,w*0.60,0.55,d*0.09,"white2")
        m.bevel_box(0,h*0.65,h*0.82,-d*0.455,w*0.48,0.30,d*0.06,"dark")
        for x in (-w*0.28,0,w*0.28):
            m.bevel_box(x,h*0.90,h*0.97,0,w*0.12,d*0.45,0.35,"metal")
            m.bevel_box(x,h*0.03,h*0.10,0,w*0.12,d*0.45,0.35,"metal")
        materials={k:MAT[k] for k in ("white","white2","dark","metal")}
    else:
        raise ValueError(f"Unknown sensor key: {key}")
    return m.obj_mtl(key,materials)
