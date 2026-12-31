"""Procedural generator for Digit.'s 30 refined watertight beveled 3D DGT1 glyph meshes.

Uses SIL OFL 1.1 Big Shoulders Display ExtraBold (800) contours solved with an exact
TrueType non-zero winding planar arrangement (shapely.ops.polygonize), deeper 1.72
extrusion, and smooth 4-step analytical circular-arc CNC bevels (mapbox-earcut caps).

Dependencies:
    pip install fonttools shapely mapbox-earcut numpy

Usage:
    python tools/generate_digit_assets.py
"""
import math
import pathlib
import struct
import numpy as np
from fontTools.ttLib import TTFont
from fontTools.pens.recordingPen import RecordingPen
from shapely.geometry import LinearRing, MultiPolygon, Polygon
from shapely.ops import polygonize, unary_union
import mapbox_earcut as earcut

PROJ = pathlib.Path(__file__).resolve().parent.parent
FONT_SRC = PROJ / "app" / "src" / "main" / "res" / "font" / "big_shoulders_display_extrabold.ttf"
MESH_OUT = PROJ / "app" / "src" / "main" / "assets" / "meshes"
MESH_OUT.mkdir(parents=True, exist_ok=True)

GLYPH_MAP = {
    "0": "0", "1": "1", "2": "2", "3": "3", "4": "4",
    "5": "5", "6": "6", "7": "7", "8": "8", "9": "9",
    "plus": "+", "minus": "-", "mul": "×", "div": "÷",
    "period": ".", "comma": ",", "percent": "%",
    "lparen": "(", "rparen": ")", "equals": "=", "colon": ":",
    "bang": "!", "E": "E", "T": "T", "O": "O", "B": "B",
    "I": "I", "G": "G", "R": "R", "S": "S",
}
MITRE_LIMIT = 2.4


def sample_quad(p0, p1, p2, steps=9):
    pts = []
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1.0 - t
        pts.append((mt * mt * p0[0] + 2 * mt * t * p1[0] + t * t * p2[0],
                    mt * mt * p0[1] + 2 * mt * t * p1[1] + t * t * p2[1]))
    return pts


def sample_cubic(p0, p1, p2, p3, steps=10):
    pts = []
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1.0 - t
        pts.append((mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0],
                    mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1]))
    return pts


def extract_nonzero_winding_glyph(tt, ch, target_height=8.0):
    cmap = tt.getBestCmap()
    if ord(ch) not in cmap:
        return None
    pen = RecordingPen()
    tt.getGlyphSet()[cmap[ord(ch)]].draw(pen)
    rings, cur, last = [], [], None
    for op, args in pen.value:
        if op == "moveTo":
            if cur and len(cur) >= 3:
                rings.append(cur)
            cur, last = [args[0]], args[0]
        elif op == "lineTo":
            cur.append(args[0])
            last = args[0]
        elif op == "qCurveTo":
            pts = list(args)
            if pts[-1] is None:
                off = pts[:-1]
                mid = ((off[-1][0] + off[0][0]) / 2, (off[-1][1] + off[0][1]) / 2)
                if not cur:
                    cur, last = [mid], mid
                for i in range(len(off)):
                    nxt = off[(i + 1) % len(off)]
                    on_pt = ((off[i][0] + nxt[0]) / 2, (off[i][1] + nxt[1]) / 2)
                    cur.extend(sample_quad(last, off[i], on_pt))
                    last = on_pt
            else:
                on_end, offs = pts[-1], pts[:-1]
                for i, off in enumerate(offs):
                    if i < len(offs) - 1:
                        mid = ((off[0] + offs[i + 1][0]) / 2, (off[1] + offs[i + 1][1]) / 2)
                        cur.extend(sample_quad(last, off, mid))
                        last = mid
                    else:
                        cur.extend(sample_quad(last, off, on_end))
                        last = on_end
        elif op == "curveTo":
            cur.extend(sample_cubic(last, *args))
            last = args[2]
        elif op in ("closePath", "endPath"):
            if cur and len(cur) >= 3:
                rings.append(cur)
            cur, last = [], None
    if cur and len(cur) >= 3:
        rings.append(cur)
    if not rings:
        return None
    cap_h = getattr(tt.get("OS/2"), "sCapHeight", 0) or (tt["head"].unitsPerEm * 0.72)
    scale = target_height / float(cap_h)
    signed_polys = []
    for r in rings:
        sr = [(x * scale, (y - cap_h * 0.5) * scale) for x, y in r]
        sa = sum(sr[i][0] * sr[(i + 1) % len(sr)][1] - sr[(i + 1) % len(sr)][0] * sr[i][1] for i in range(len(sr))) * 0.5
        if abs(sa) < 0.005:
            continue
        p = Polygon(sr).buffer(0)
        if not p.is_empty and p.area > 0.005:
            signed_polys.append((p, -1 if sa > 0 else 1))
    if not signed_polys:
        return None
    boundaries = unary_union([p.boundary for p, _ in signed_polys])
    filled = [
        f for f in polygonize(boundaries)
        if f.area >= 0.002 and sum(sgn for p, sgn in signed_polys if p.contains(f.representative_point())) != 0
    ]
    if not filled:
        return None
    return unary_union(filled).simplify(0.006, preserve_topology=True).buffer(0)


def iter_polygons(geom):
    if isinstance(geom, Polygon):
        if not geom.is_empty and geom.area > 0.002:
            yield geom
    elif isinstance(geom, MultiPolygon):
        for g in geom.geoms:
            if not g.is_empty and g.area > 0.002:
                yield g


def orient_ccw_ring(coords):
    ring = list(coords)[:-1]
    if len(ring) < 3:
        return []
    a = sum(ring[i][0] * ring[(i + 1) % len(ring)][1] - ring[(i + 1) % len(ring)][0] * ring[i][1] for i in range(len(ring)))
    if a < 0:
        ring.reverse()
    return ring


def triangulate_poly(poly):
    rings = [list(poly.exterior.coords)[:-1]]
    for intr in poly.interiors:
        h = list(intr.coords)[:-1]
        if len(h) >= 3:
            rings.append(h)
    verts, ring_ends = [], []
    for r in rings:
        verts.extend(r)
        ring_ends.append(len(verts))
    arr = np.array(verts, dtype=np.float32)
    ends = np.array(ring_ends, dtype=np.uint32)
    tris = earcut.triangulate_float32(arr, ends)
    return arr, tris.reshape(-1, 3)


def build_extruded_glyph(geom, depth=1.72, bevel=0.145, bevel_steps=4):
    pos, norm, uv, indices, edge_indices = [], [], [], [], []
    minx, miny, maxx, maxy = geom.bounds
    gw, gh = max(maxx - minx, 0.01), max(maxy - miny, 0.01)
    cx, half_z = (minx + maxx) * 0.5, depth * 0.5

    def add_vert(px, py, pz, nx, ny, nz):
        idx = len(pos) // 3
        pos.extend((px - cx, py, pz))
        ln = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
        norm.extend((nx / ln, ny / ln, nz / ln))
        uv.extend(((px - minx) / gw, (py - miny) / gh))
        return idx

    def add_tri(a, b, c):
        ax, ay, az = pos[a * 3], pos[a * 3 + 1], pos[a * 3 + 2]
        bx, by, bz = pos[b * 3], pos[b * 3 + 1], pos[b * 3 + 2]
        cx_, cy_, cz_ = pos[c * 3], pos[c * 3 + 1], pos[c * 3 + 2]
        ux, uy, uz = bx - ax, by - ay, bz - az
        vx, vy, vz = cx_ - ax, cy_ - ay, cz_ - az
        if math.sqrt((uy * vz - uz * vy) ** 2 + (uz * vx - ux * vz) ** 2 + (ux * vy - uy * vx) ** 2) >= 2e-5:
            indices.extend((a, b, c))

    base_rings = []
    for poly in iter_polygons(geom):
        base_rings.append((orient_ccw_ring(poly.exterior.coords), True))
        for intr in poly.interiors:
            r = orient_ccw_ring(intr.coords)
            if r:
                r.reverse()
                base_rings.append((r, False))

    ring_meta = []
    for ring, is_outer in base_rings:
        n = len(ring)
        if n < 3:
            continue
        edge_norms = []
        for i in range(n):
            x0, y0 = ring[i]
            x1, y1 = ring[(i + 1) % n]
            dx, dy = x1 - x0, y1 - y0
            ln = math.hypot(dx, dy) or 1.0
            edge_norms.append((dy / ln, -dx / ln))
        v_norms, smooth_norms = [], []
        for i in range(n):
            n0, n1 = edge_norms[(i - 1) % n], edge_norms[i]
            dot = n0[0] * n1[0] + n0[1] * n1[1]
            mx, my = n0[0] + n1[0], n0[1] + n1[1]
            ml = math.hypot(mx, my)
            if ml < 1e-4 or dot < -0.96:
                v_norms.append((n1[0], n1[1], 1.0))
                smooth_norms.append((n1[0], n1[1]))
            else:
                ux, uy = mx / ml, my / ml
                miter = min(1.0 / max(math.sqrt(max((1.0 + dot) * 0.5, 0.0)), 0.28), MITRE_LIMIT)
                v_norms.append((ux, uy, miter))
                smooth_norms.append((ux, uy))
        ring_meta.append((ring, is_outer, edge_norms, v_norms, smooth_norms))

    orig_polys = list(iter_polygons(geom))
    orig_holes = sum(len(p.interiors) for p in orig_polys)
    eff_bevel = bevel
    while eff_bevel > 0.03:
        ok = True
        cap_test = geom.buffer(-eff_bevel, join_style=2, mitre_limit=MITRE_LIMIT).buffer(0)
        tp = list(iter_polygons(cap_test))
        th = sum(len(p.interiors) for p in tp)
        if cap_test.is_empty or len(tp) != len(orig_polys) or th != orig_holes or cap_test.area < geom.area * 0.25:
            ok = False
        if ok:
            for ring, _, _, v_norms, _ in ring_meta:
                off = [(ring[i][0] - v_norms[i][0] * v_norms[i][2] * eff_bevel,
                        ring[i][1] - v_norms[i][1] * v_norms[i][2] * eff_bevel) for i in range(len(ring))]
                if not LinearRing(off + [off[0]]).is_simple or not Polygon(off).is_valid:
                    ok = False
                    break
                for i in range(len(ring)):
                    j = (i + 1) % len(ring)
                    if (ring[j][0] - ring[i][0]) * (off[j][0] - off[i][0]) + (ring[j][1] - ring[i][1]) * (off[j][1] - off[i][1]) <= 0.0:
                        ok = False
                        break
                if not ok:
                    break
        if ok:
            break
        eff_bevel *= 0.80

    layers = []
    for s in range(bevel_steps + 1):
        ang = (math.pi * 0.5) * (s / bevel_steps)
        layers.append((eff_bevel * (1.0 - math.sin(ang)), -half_z + eff_bevel * (1.0 - math.cos(ang))))
    for s in range(bevel_steps + 1):
        ang = (math.pi * 0.5) * (s / bevel_steps)
        layers.append((eff_bevel * (1.0 - math.cos(ang)), half_z - eff_bevel * (1.0 - math.sin(ang))))

    inner_outers, inner_holes = [], []
    for ring, is_outer, _, v_norms, _ in ring_meta:
        off = [(ring[i][0] - v_norms[i][0] * v_norms[i][2] * eff_bevel,
                ring[i][1] - v_norms[i][1] * v_norms[i][2] * eff_bevel) for i in range(len(ring))]
        (inner_outers if is_outer else inner_holes).append(off)
    cap_polys = []
    for outer in inner_outers:
        op = Polygon(outer)
        holes = [h for h in inner_holes if op.contains(Polygon(h).representative_point())]
        cp = Polygon(outer, holes)
        cap_polys.append(cp if cp.is_valid else cp.buffer(0))
    cap_geom = unary_union(cap_polys).buffer(0)

    for poly in iter_polygons(cap_geom):
        arr, tris = triangulate_poly(poly)
        bf = len(pos) // 3
        for vx, vy in arr:
            add_vert(float(vx), float(vy), half_z, 0.0, 0.0, 1.0)
        for t0, t1, t2 in tris:
            add_tri(bf + int(t0), bf + int(t1), bf + int(t2))
        bb = len(pos) // 3
        for vx, vy in arr:
            add_vert(float(vx), float(vy), -half_z, 0.0, 0.0, -1.0)
        for t0, t1, t2 in tris:
            add_tri(bb + int(t0), bb + int(t2), bb + int(t1))

    def layer_nz(l_idx):
        if l_idx <= bevel_steps:
            ang = (math.pi * 0.5) * (l_idx / bevel_steps)
            return math.sin(ang), -math.cos(ang)
        ang = (math.pi * 0.5) * ((l_idx - (bevel_steps + 1)) / bevel_steps)
        return math.cos(ang), math.sin(ang)

    for ring, _, edge_norms, v_norms, smooth_norms in ring_meta:
        n = len(ring)
        for li in range(len(layers) - 1):
            in0, z0 = layers[li]
            in1, z1 = layers[li + 1]
            nr0, nz0 = layer_nz(li)
            nr1, nz1 = layer_nz(li + 1)
            is_outer_rim = (li == 0 or li == bevel_steps or li == len(layers) - 2)
            for i in range(n):
                j = (i + 1) % n
                x0, y0 = ring[i]
                x1, y1 = ring[j]
                ux0, uy0, m0 = v_norms[i]
                ux1, uy1, m1 = v_norms[j]
                enx, eny = edge_norms[i]
                dot_i = edge_norms[(i - 1) % n][0] * enx + edge_norms[(i - 1) % n][1] * eny
                dot_j = enx * edge_norms[j][0] + eny * edge_norms[j][1]
                rnx0, rny0 = smooth_norms[i] if dot_i > 0.78 else (enx, eny)
                rnx1, rny1 = smooth_norms[j] if dot_j > 0.78 else (enx, eny)
                p0 = (x0 - ux0 * m0 * in0, y0 - uy0 * m0 * in0, z0)
                p1 = (x1 - ux1 * m1 * in0, y1 - uy1 * m1 * in0, z0)
                q0 = (x0 - ux0 * m0 * in1, y0 - uy0 * m0 * in1, z1)
                q1 = (x1 - ux1 * m1 * in1, y1 - uy1 * m1 * in1, z1)
                if li == bevel_steps:
                    v0, v1, v2, v3 = (
                        add_vert(*p0, rnx0, rny0, 0.0),
                        add_vert(*p1, rnx1, rny1, 0.0),
                        add_vert(*q1, rnx1, rny1, 0.0),
                        add_vert(*q0, rnx0, rny0, 0.0),
                    )
                else:
                    v0, v1, v2, v3 = (
                        add_vert(*p0, rnx0 * nr0, rny0 * nr0, nz0),
                        add_vert(*p1, rnx1 * nr0, rny1 * nr0, nz0),
                        add_vert(*q1, rnx1 * nr1, rny1 * nr1, nz1),
                        add_vert(*q0, rnx0 * nr1, rny0 * nr1, nz1),
                    )
                add_tri(v0, v1, v2)
                add_tri(v0, v2, v3)
                if is_outer_rim:
                    edge_indices.extend((v0, v1, v2, v3))

    pa = np.array(pos, dtype=np.float32).reshape(-1, 3)
    return {
        "vc": len(pa), "ic": len(indices),
        "bounds": (float(pa[:, 0].min()), float(pa[:, 1].min()), float(pa[:, 2].min()),
                   float(pa[:, 0].max()), float(pa[:, 1].max()), float(pa[:, 2].max())),
        "pos": pos, "norm": norm, "uv": uv, "idx": indices, "edges": edge_indices,
    }


def write_dgt1(name, data):
    minx, miny, minz, maxx, maxy, maxz = data["bounds"]
    buf = struct.pack("<4sIIffffff", b"DGT1", data["vc"], data["ic"], minx, miny, minz, maxx, maxy, maxz)
    buf += np.array(data["pos"], dtype=np.float32).tobytes()
    buf += np.array(data["norm"], dtype=np.float32).tobytes()
    buf += np.array(data["uv"], dtype=np.float32).tobytes()
    buf += np.array(data["idx"], dtype=np.uint32).tobytes()
    (MESH_OUT / f"{name}.mesh").write_bytes(buf)
    edges = data["edges"]
    ebuf = struct.pack("<I", len(edges)) + (np.array(edges, dtype=np.uint32).tobytes() if edges else b"")
    (MESH_OUT / f"{name}.edges").write_bytes(ebuf)


def main():
    tt = TTFont(FONT_SRC)
    total = 0
    for key, ch in GLYPH_MAP.items():
        geom = extract_nonzero_winding_glyph(tt, ch, target_height=8.0)
        mesh = build_extruded_glyph(geom, depth=1.72, bevel=0.145, bevel_steps=4)
        write_dgt1(f"glyph-{key}", mesh)
        total += (MESH_OUT / f"glyph-{key}.mesh").stat().st_size + (MESH_OUT / f"glyph-{key}.edges").stat().st_size
    print(f"Generated {len(GLYPH_MAP)} refined watertight Big Shoulders Display ExtraBold 3D glyphs ({total / 1024:.1f} KB)")


if __name__ == "__main__":
    main()
