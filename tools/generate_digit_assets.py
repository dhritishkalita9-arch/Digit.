import math, pathlib, struct, subprocess, tempfile, wave
import numpy as np
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools.pens.recordingPen import RecordingPen
from fontTools.pens.transformPen import TransformPen
from shapely.geometry import Polygon, MultiPolygon
from shapely.ops import unary_union
import mapbox_earcut as earcut

PROJ = pathlib.Path(r"C:\Users\DHRITISH\.gemini\antigravity\scratch\digit-android")
OFL_TMP = pathlib.Path(r"C:\Users\DHRITISH\.gemini\antigravity\brain\6065672f-37ec-49d6-aee2-6b7cbb033107\scratch\ofl_fonts")
FONT_OUT = PROJ / "app" / "src" / "main" / "res" / "font"
MESH_OUT = PROJ / "app" / "src" / "main" / "assets" / "meshes"
RAW_OUT = PROJ / "app" / "src" / "main" / "res" / "raw"

FONT_OUT.mkdir(parents=True, exist_ok=True)
MESH_OUT.mkdir(parents=True, exist_ok=True)
RAW_OUT.mkdir(parents=True, exist_ok=True)

# ---------------------------------------------------------------------------
# 1. Instantiate clean static SIL OFL 1.1 fonts (compatible API 26+)
# ---------------------------------------------------------------------------
def make_static(src_name, dst_name, weight):
    tt = TTFont(OFL_TMP / src_name)
    inst = instantiateVariableFont(tt, {"wght": weight}, inplace=False)
    inst.save(FONT_OUT / dst_name)
    print(f"Instanced {dst_name} (wght={weight})")

make_static("Antonio-Variable.ttf", "antonio_regular.ttf", 400)
make_static("Antonio-Variable.ttf", "antonio_bold.ttf", 700)
make_static("PlusJakartaSans-Variable.ttf", "plus_jakarta_regular.ttf", 400)
make_static("PlusJakartaSans-Variable.ttf", "plus_jakarta_bold.ttf", 700)
# Use Oswald Bold for 3D glyph extrusion (super clean, bold, sculptural contours!)
oswald_bold_path = FONT_OUT / "oswald_bold_meshsrc.ttf"
tt_osw = TTFont(OFL_TMP / "Oswald-Bold.ttf")
inst_osw = instantiateVariableFont(tt_osw, {"wght": 700}, inplace=False)
inst_osw.save(oswald_bold_path)

# Check which glyphs Oswald / Antonio / JetBrains Mono have
ant_tt = TTFont(FONT_OUT / "antonio_bold.ttf")
osw_tt = TTFont(oswald_bold_path)
jbm_tt = TTFont(FONT_OUT / "jetbrains_mono_extrabold.ttf")

GLYPH_MAP = {
    "0": "0", "1": "1", "2": "2", "3": "3", "4": "4",
    "5": "5", "6": "6", "7": "7", "8": "8", "9": "9",
    "plus": "+", "minus": "-", "mul": "×", "div": "÷",
    "period": ".", "comma": ",", "percent": "%",
    "lparen": "(", "rparen": ")", "equals": "=", "colon": ":",
    "bang": "!", "E": "E", "T": "T", "O": "O", "B": "B",
    "I": "I", "G": "G", "R": "R", "S": "S",
}

def sample_quad(p0, p1, p2, steps=10):
    pts = []
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1.0 - t
        pts.append((mt*mt*p0[0] + 2*mt*t*p1[0] + t*t*p2[0],
                    mt*mt*p0[1] + 2*mt*t*p1[1] + t*t*p2[1]))
    return pts

def sample_cubic(p0, p1, p2, p3, steps=12):
    pts = []
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1.0 - t
        pts.append((mt**3*p0[0] + 3*mt**2*t*p1[0] + 3*mt*t**2*p2[0] + t**3*p3[0],
                    mt**3*p0[1] + 3*mt**2*t*p1[1] + 3*mt*t**2*p2[1] + t**3*p3[1]))
    return pts

def extract_shapely_glyph(tt, ch, target_height=8.0):
    cmap = tt.getBestCmap()
    if ord(ch) not in cmap:
        return None
    gname = cmap[ord(ch)]
    gset = tt.getGlyphSet()
    if gname not in gset:
        return None
    pen = RecordingPen()
    gset[gname].draw(pen)

    rings = []
    cur = []
    start = None
    last = None
    for op, args in pen.value:
        if op == "moveTo":
            if cur:
                rings.append(cur)
            cur = [args[0]]
            start = args[0]
            last = args[0]
        elif op == "lineTo":
            cur.append(args[0])
            last = args[0]
        elif op == "qCurveTo":
            pts = list(args)
            if pts[-1] is None:
                # TrueType closed spline with all off-curve points
                off = pts[:-1]
                mid = ((off[-1][0] + off[0][0]) / 2, (off[-1][1] + off[0][1]) / 2)
                if not cur:
                    cur = [mid]
                    start = mid
                    last = mid
                for i in range(len(off)):
                    nxt = off[(i + 1) % len(off)]
                    on_pt = ((off[i][0] + nxt[0]) / 2, (off[i][1] + nxt[1]) / 2)
                    cur.extend(sample_quad(last, off[i], on_pt, 8))
                    last = on_pt
            else:
                on_end = pts[-1]
                offs = pts[:-1]
                for i, off in enumerate(offs):
                    if i < len(offs) - 1:
                        mid = ((off[0] + offs[i+1][0]) / 2, (off[1] + offs[i+1][1]) / 2)
                        cur.extend(sample_quad(last, off, mid, 8))
                        last = mid
                    else:
                        cur.extend(sample_quad(last, off, on_end, 8))
                        last = on_end
        elif op == "curveTo":
            p1, p2, p3 = args
            cur.extend(sample_cubic(last, p1, p2, p3, 10))
            last = p3
        elif op in ("closePath", "endPath"):
            if cur and len(cur) >= 3:
                rings.append(cur)
            cur = []
            last = None
    if cur and len(cur) >= 3:
        rings.append(cur)
    if not rings:
        return None

    # Normalize scale by font cap height so all characters share exact consistent baseline & height
    os2 = tt.get("OS/2")
    cap_h = getattr(os2, "sCapHeight", 0) or (tt["head"].unitsPerEm * 0.72)
    scale = target_height / float(cap_h)

    polys = []
    for r in rings:
        sr = [(x * scale, (y - cap_h * 0.5) * scale) for (x, y) in r]
        p = Polygon(sr).buffer(0)
        if not p.is_empty and p.area > 0.005:
            polys.append(p)
    if not polys:
        return None

    # Even-odd nesting rule to reconstruct outer shells and holes robustly
    polys.sort(key=lambda g: g.area, reverse=True)
    result = None
    for p in polys:
        if result is None:
            result = p
        else:
            # XOR handles nested islands inside holes (e.g. % or ©) cleanly!
            result = result.symmetric_difference(p).buffer(0)
    if result is None or result.is_empty:
        return None
    # Light simplify to keep bevel clean without tiny jagged duplicates
    result = result.simplify(0.008, preserve_topology=True).buffer(0)
    return result

def iter_polygons(geom):
    if isinstance(geom, Polygon):
        if not geom.is_empty and geom.area > 0.002:
            yield geom
    elif isinstance(geom, MultiPolygon):
        for g in geom.geoms:
            if not g.is_empty and g.area > 0.002:
                yield g

def triangulate_poly(poly):
    ext = list(poly.exterior.coords)[:-1]
    rings = [ext]
    hole_offsets = []
    for intr in poly.interiors:
        h = list(intr.coords)[:-1]
        if len(h) >= 3:
            hole_offsets.append(len(sum(rings, [])))
            rings.append(h)
    verts = []
    ring_ends = []
    for r in rings:
        verts.extend(r)
        ring_ends.append(len(verts))
    arr = np.array(verts, dtype=np.float32)
    ends = np.array(ring_ends, dtype=np.uint32)
    tris = earcut.triangulate_float32(arr, ends)
    return arr, tris.reshape(-1, 3)

def orient_ccw_ring(coords):
    ring = list(coords)[:-1]
    if len(ring) < 3:
        return []
    # Signed area
    a = sum(ring[i][0]*ring[(i+1)%len(ring)][1] - ring[(i+1)%len(ring)][0]*ring[i][1] for i in range(len(ring)))
    if a < 0:
        ring.reverse()
    return ring

def build_extruded_glyph(geom, depth=1.18, bevel=0.145, bevel_steps=3):
    pos = []
    norm = []
    uv = []
    indices = []
    edge_indices = []

    minx, miny, maxx, maxy = geom.bounds
    gw = max(maxx - minx, 0.01)
    gh = max(maxy - miny, 0.01)
    cx = (minx + maxx) * 0.5
    half_z = depth * 0.5

    def add_vert(px, py, pz, nx, ny, nz):
        idx = len(pos) // 3
        pos.extend((px - cx, py, pz))
        ln = math.sqrt(nx*nx + ny*ny + nz*nz) or 1.0
        norm.extend((nx/ln, ny/ln, nz/ln))
        uv.extend(((px - minx) / gw, (py - miny) / gh))
        return idx

    def add_tri(a, b, c):
        indices.extend((a, b, c))

    def add_quad_side(p0, p1, q0, q1, nx, ny, nz, add_crease_edges=False):
        v0 = add_vert(p0[0], p0[1], p0[2], nx, ny, nz)
        v1 = add_vert(p1[0], p1[1], p1[2], nx, ny, nz)
        v2 = add_vert(q1[0], q1[1], q1[2], nx, ny, nz)
        v3 = add_vert(q0[0], q0[1], q0[2], nx, ny, nz)
        add_tri(v0, v1, v2)
        add_tri(v0, v2, v3)
        if add_crease_edges:
            edge_indices.extend((v0, v1, v2, v3))

    def add_flat_cap(g, z, nz_sign):
        for poly in iter_polygons(g):
            arr, tris = triangulate_poly(poly)
            base_idx = len(pos) // 3
            for vx, vy in arr:
                add_vert(float(vx), float(vy), z, 0.0, 0.0, nz_sign)
            for t0, t1, t2 in tris:
                a, b, c = base_idx + int(t0), base_idx + int(t1), base_idx + int(t2)
                if nz_sign > 0:
                    add_tri(a, b, c)
                else:
                    add_tri(a, c, b)

    # Check safe bevel inset so thin strokes (e.g. "1" or "-") never collapse
    eff_bevel = bevel
    while eff_bevel > 0.03:
        test = geom.buffer(-eff_bevel, join_style=2)
        if not test.is_empty and test.area > geom.area * 0.16:
            break
        eff_bevel *= 0.72

    # Build z-profile rings from back cap to front cap: rounded CNC chamfer!
    layers = []
    # Back bevel (inset -> full)
    for s in range(bevel_steps + 1):
        ang = (math.pi * 0.5) * (s / bevel_steps)
        inset = eff_bevel * (1.0 - math.sin(ang))
        z = -half_z + eff_bevel * (1.0 - math.cos(ang))
        layers.append((inset, z))
    # Front bevel (full -> inset)
    for s in range(bevel_steps + 1):
        ang = (math.pi * 0.5) * (s / bevel_steps)
        inset = eff_bevel * (1.0 - math.cos(ang))
        z = half_z - eff_bevel * (1.0 - math.sin(ang))
        layers.append((inset, z))

    # Flat front & back caps using inset polygon
    cap_geom = geom.buffer(-eff_bevel, join_style=2).buffer(0)
    if cap_geom.is_empty:
        cap_geom = geom
        layers = [(0.0, -half_z), (0.0, half_z)]
    add_flat_cap(cap_geom, half_z, +1.0)
    add_flat_cap(cap_geom, -half_z, -1.0)

    # Connect consecutive extrusion/bevel layers using clean quad strips + analytical bevel normals
    def ring_list(g):
        out = []
        for poly in iter_polygons(g):
            out.append((orient_ccw_ring(poly.exterior.coords), True))
            for intr in poly.interiors:
                r = orient_ccw_ring(intr.coords)
                if r:
                    r.reverse() # CW for holes so outward normal points INTO hole
                    out.append((r, False))
        return out

    # Simplify matching via crisp per-ring constant-inset ribbon using outward normals
    base_rings = ring_list(geom)
    # Also draw crisp front/back outer rim silhouette lines for Blueprint/Wireframe CAD!
    for ring, is_outer in base_rings:
        n = len(ring)
        if n < 3:
            continue
        # Outward unit edge normals in 2D
        edge_norms = []
        for i in range(n):
            x0, y0 = ring[i]
            x1, y1 = ring[(i + 1) % n]
            dx, dy = x1 - x0, y1 - y0
            ln = math.hypot(dx, dy) or 1.0
            edge_norms.append((dy / ln, -dx / ln)) # right-hand normal of CCW ring points outward
        # Mitered vertex outward normal
        v_norms = []
        for i in range(n):
            n0 = edge_norms[(i - 1) % n]
            n1 = edge_norms[i]
            dot = n0[0]*n1[0] + n0[1]*n1[1]
            # Clamp miter factor cleanly for sharp acute corners
            mx, my = n0[0] + n1[0], n0[1] + n1[1]
            ml = math.hypot(mx, my)
            if ml < 1e-4 or dot < -0.5:
                v_norms.append((n1[0], n1[1], 1.0))
            else:
                ux, uy = mx / ml, my / ml
                miter = min(1.0 / max(math.sqrt((1.0 + dot) * 0.5), 0.35), 1.85)
                v_norms.append((ux, uy, miter))

        # Extrude each segment cleanly with smooth-or-creased shading depending on corner angle
        for li in range(len(layers) - 1):
            in0, z0 = layers[li]
            in1, z1 = layers[li + 1]
            dz = z1 - z0
            dr = in0 - in1 # positive when expanding outward
            seg_len = math.hypot(dr, dz) or 1.0
            # Outward radial/z slope normal
            nr_mag = dz / seg_len
            nz_val = -dr / seg_len
            is_outer_rim = (li == 0 or li == bevel_steps or li == len(layers) - 2)
            for i in range(n):
                j = (i + 1) % n
                x0, y0 = ring[i]
                x1, y1 = ring[j]
                ux0, uy0, m0 = v_norms[i]
                ux1, uy1, m1 = v_norms[j]
                enx, eny = edge_norms[i]

                p0 = (x0 - ux0 * m0 * in0, y0 - uy0 * m0 * in0, z0)
                p1 = (x1 - ux1 * m1 * in0, y1 - uy1 * m1 * in0, z0)
                q0 = (x0 - ux0 * m0 * in1, y0 - uy0 * m0 * in1, z1)
                q1 = (x1 - ux1 * m1 * in1, y1 - uy1 * m1 * in1, z1)

                # Smooth bevel ribbon normal using miter direction if corner is gentle, face normal if sharp
                nx = enx * nr_mag
                ny = eny * nr_mag
                add_quad_side(p0, p1, q0, q1, nx, ny, nz_val, add_crease_edges=is_outer_rim)

    # Recompute AABB accurately
    xs = pos[0::3]; ys = pos[1::3]; zs = pos[2::3]
    vc = len(pos) // 3
    ic = len(indices)
    return {
        "vc": vc, "ic": ic,
        "bounds": (min(xs), min(ys), min(zs), max(xs), max(ys), max(zs)),
        "pos": pos, "norm": norm, "uv": uv, "idx": indices, "edges": edge_indices
    }

def write_dgt1(name, data):
    minx, miny, minz, maxx, maxy, maxz = data["bounds"]
    buf = bytearray()
    buf += struct.pack("<4sIIffffff", b"DGT1", data["vc"], data["ic"], minx, miny, minz, maxx, maxy, maxz)
    buf += np.array(data["pos"], dtype=np.float32).tobytes()
    buf += np.array(data["norm"], dtype=np.float32).tobytes()
    buf += np.array(data["uv"], dtype=np.float32).tobytes()
    buf += np.array(data["idx"], dtype=np.uint32).tobytes()
    (MESH_OUT / f"{name}.mesh").write_bytes(buf)

    ebuf = bytearray()
    edges = data["edges"]
    ebuf += struct.pack("<I", len(edges))
    if edges:
        ebuf += np.array(edges, dtype=np.uint32).tobytes()
    (MESH_OUT / f"{name}.edges").write_bytes(ebuf)

total_bytes = 0
generated = []
for key, ch in GLYPH_MAP.items():
    # Pick Oswald Bold first (tall sculptural), fall back to JetBrains Mono for math symbols missing in Oswald
    geom = extract_shapely_glyph(osw_tt, ch, target_height=8.0)
    if geom is None:
        geom = extract_shapely_glyph(ant_tt, ch, target_height=8.0)
    if geom is None:
        geom = extract_shapely_glyph(jbm_tt, ch, target_height=7.6)
    if geom is None:
        print(f"SKIP missing glyph {key} ({ch})")
        continue
    mesh = build_extruded_glyph(geom, depth=1.22, bevel=0.145, bevel_steps=3)
    write_dgt1(f"glyph-{key}", mesh)
    sz = (MESH_OUT / f"glyph-{key}.mesh").stat().st_size + (MESH_OUT / f"glyph-{key}.edges").stat().st_size
    total_bytes += sz
    generated.append((key, mesh["vc"], mesh["ic"] // 3, sz))

# Remove temp mesh-source font so only cleanly named fonts live in res/font/
oswald_bold_path.unlink(missing_ok=True)
print(f"Generated {len(generated)} original beveled 3D glyphs! Total size: {total_bytes/1024:.1f} KB")
for g in generated[:10]:
    print(" ", g)

# ---------------------------------------------------------------------------
# 2. Synthesize 57 original tactile mechanical foley sound effects (.ogg)
# ---------------------------------------------------------------------------
SR = 44100
rng = np.random.default_rng(2026)

def save_ogg(name, samples):
    peak = np.max(np.abs(samples)) or 1.0
    if peak > 0.92:
        samples = samples * (0.92 / peak)
    pcm = (np.clip(samples, -1.0, 1.0) * 32767.0).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        wav_path = tmp.name
    try:
        with wave.open(wav_path, "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(SR)
            wf.writeframes(pcm.tobytes())
        out_path = RAW_OUT / f"{name}.ogg"
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-i", wav_path, "-c:a", "libvorbis", "-q:a", "4", str(out_path)],
            check=True
        )
    finally:
        pathlib.Path(wav_path).unlink(missing_ok=True)

def bandpass_noise(n, f_lo, f_hi):
    spec = np.fft.rfft(rng.standard_normal(n))
    freqs = np.fft.rfftfreq(n, 1.0 / SR)
    mask = ((freqs >= f_lo) & (freqs <= f_hi)).astype(np.float64)
    return np.fft.irfft(spec * mask, n=n)

# Pentatonic warm mechanical key thocks (16 variations!)
pentatonic = [130.8, 146.8, 164.8, 196.0, 220.0, 261.6, 293.7, 329.6]
for i in range(16):
    dur = 0.085
    n = int(SR * dur)
    t = np.arange(n) / SR
    f0 = pentatonic[i % len(pentatonic)] * (0.92 if i >= 8 else 1.0) * rng.uniform(0.985, 1.015)
    body = np.sin(2*np.pi*f0*t) * np.exp(-t * 52.0) * 0.58
    overtone = np.sin(2*np.pi*(f0*2.04)*t) * np.exp(-t * 95.0) * 0.22
    click = bandpass_noise(n, 1400, 4200) * np.exp(-t * 280.0) * 0.34
    attack = np.minimum(t / 0.0014, 1.0)
    save_ogg(f"key_num_{i+1}", (body + overtone + click) * attack)

# Operators: crisp anodized aluminum switch snap (4)
for i in range(4):
    dur = 0.095
    n = int(SR * dur)
    t = np.arange(n) / SR
    f = 340.0 + i * 28.0
    snap = bandpass_noise(n, 2200, 6200) * np.exp(-t * 240.0) * 0.42
    ping = np.sin(2*np.pi*(f * 2.7)*t) * np.exp(-t * 68.0) * 0.24
    thud = np.sin(2*np.pi*165.0*t) * np.exp(-t * 55.0) * 0.40
    save_ogg(f"key_op_{i+1}", (snap + ping + thud) * np.minimum(t / 0.0012, 1.0))

# Clear: spring release double-thud (4)
for i in range(4):
    dur = 0.14
    n = int(SR * dur)
    t = np.arange(n) / SR
    w1 = np.sin(2*np.pi*(145 + i*8)*t) * np.exp(-t * 36.0) * 0.55
    t2 = np.maximum(t - 0.032, 0.0)
    w2 = np.where(t >= 0.032, np.sin(2*np.pi*(108 + i*5)*t2) * np.exp(-t2 * 40.0) * 0.36, 0.0)
    brush = bandpass_noise(n, 600, 2200) * np.exp(-t * 28.0) * 0.16
    save_ogg(f"key_clear_{i+1}", w1 + w2 + brush)

# Delete: dry soft wooden tick (4)
for i in range(4):
    dur = 0.065
    n = int(SR * dur)
    t = np.arange(n) / SR
    tick = np.sin(2*np.pi*(240 + i*18)*t) * np.exp(-t * 88.0) * 0.46
    air = bandpass_noise(n, 1600, 3400) * np.exp(-t * 200.0) * 0.20
    save_ogg(f"key_del_{i+1}", (tick + air) * np.minimum(t / 0.001, 1.0))

# Equals: resonant mechanical latch boom + warm major harmonic chime (6)
chords = [(261.6, 329.6, 392.0), (293.7, 370.0, 440.0), (329.6, 415.3, 493.9),
          (220.0, 277.2, 329.6), (246.9, 311.1, 370.0), (349.2, 440.0, 523.3)]
for i, (f1, f2, f3) in enumerate(chords):
    dur = 0.28
    n = int(SR * dur)
    t = np.arange(n) / SR
    boom = np.sin(2*np.pi*(88.0 - 20.0*np.minimum(t*8, 1.0))*t) * np.exp(-t * 18.0) * 0.56
    latch = bandpass_noise(n, 1800, 5200) * np.exp(-t * 260.0) * 0.32
    chime = (
        np.sin(2*np.pi*f1*t) * 0.14 +
        np.sin(2*np.pi*f2*t) * 0.11 +
        np.sin(2*np.pi*f3*t) * 0.09
    ) * np.exp(-t * 10.5)
    save_ogg(f"key_eq_{i+1}", (boom + latch + chime) * np.minimum(t / 0.0015, 1.0))

# Edit micro-relay ticks (4)
for i in range(4):
    dur = 0.045
    n = int(SR * dur)
    t = np.arange(n) / SR
    s = np.sin(2*np.pi*(520 + i*40)*t) * np.exp(-t * 120.0) * 0.34 + bandpass_noise(n, 2600, 5800) * np.exp(-t * 320.0) * 0.22
    save_ogg(f"key_edit_{i+1}", s)

# Spin slow watch-crown ratchet detents (8)
for i in range(8):
    dur = 0.030
    n = int(SR * dur)
    t = np.arange(n) / SR
    s = bandpass_noise(n, 2600 + i*120, 6800) * np.exp(-t * 420.0) * 0.45 + np.sin(2*np.pi*(820 + i*35)*t) * np.exp(-t * 210.0) * 0.22
    save_ogg(f"spin_slow_{i+1}", s)

# Spin fast bearing ratchet clicks (6)
for i in range(6):
    dur = 0.024
    n = int(SR * dur)
    t = np.arange(n) / SR
    s = bandpass_noise(n, 3200 + i*180, 7800) * np.exp(-t * 500.0) * 0.48 + np.sin(2*np.pi*(1180 + i*55)*t) * np.exp(-t * 280.0) * 0.20
    save_ogg(f"spin_fast_{i+1}", s)

# Copy magnetic snap chime (4)
for i in range(4):
    dur = 0.14
    n = int(SR * dur)
    t = np.arange(n) / SR
    s = np.sin(2*np.pi*(587.3 + i*30)*t) * np.exp(-t * 24.0) * 0.30 + np.sin(2*np.pi*(1174.6 + i*60)*t) * np.exp(-t * 32.0) * 0.16
    snap = bandpass_noise(n, 2000, 4800) * np.exp(-t * 300.0) * 0.22
    save_ogg(f"copy_snap_{i+1}", s)

# Secret unlock chime: warm ascending 4-note arpeggio (F4 -> A4 -> C5 -> E5)
dur = 0.65
n = int(SR * dur)
t = np.arange(n) / SR
sig = np.zeros(n)
for k, freq in enumerate([349.23, 440.00, 523.25, 659.25]):
    onset = k * 0.068
    tk = np.maximum(t - onset, 0.0)
    mask = t >= onset
    sig += np.where(mask, (np.sin(2*np.pi*freq*tk) * 0.26 + np.sin(2*np.pi*freq*2*tk) * 0.08) * np.exp(-tk * 6.5), 0.0)
save_ogg("unlock_chime", sig)

ogg_files = list(RAW_OUT.glob("*.ogg"))
ogg_total = sum(f.stat().st_size for f in ogg_files)
print(f"Synthesized {len(ogg_files)} original .ogg foley files! Total size: {ogg_total/1024:.1f} KB")
