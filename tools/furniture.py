"""Builds assets/furniture.bin from the Kenney Furniture Kit (CC0) and a few models made here.

Run from the project root when the list in Room.java changes. The app itself never needs the kit.
Each model name comes from the g("name", ...) lines in Room.java.

Format, big-endian: int model count, then for each model: UTF name, short materials, short triangles,
then for each material: int rgb, byte shade, short triangles, then nine shorts per triangle, in units of 1/4096.
Shade 0 keeps its colour, -1 shows a photo, and any other value follows the colour the player picks, as a percentage.
"""
import os, re, struct

KIT = 'kenney_furniture-kit/Models/OBJ format'
OUT = 'assets/furniture.bin'
FOLLOW = {'carpet': 'carpet', 'carpetDarker': 'carpet', 'wood': 'wood', 'woodDark': 'wood'}
COLORS = {'wood': (.55, .35, .18), 'brick': (.66, .36, .27), 'stone': (.78, .75, .69), 'soot': (.12, .09, .08), 'flame': (1, .62, .12),
          'gold': (.86, .65, .22), 'photo': (.9, .88, .82), 'fur': (.9, .55, .2), 'dark': (.1, .1, .1), 'pink': (.95, .6, .65)}


def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def area(t): return dot(*[cross(sub(t[1], t[0]), sub(t[2], t[0]))] * 2) ** .5 / 2
def lum(c): return .3 * c[0] + .59 * c[1] + .11 * c[2]


def read_kit(name):
    """Returns {material: triangles}, with every triangle wound so its normal faces outward."""
    colors, mat = {}, None
    for line in open(f'{KIT}/{name}.mtl'):
        p = line.split()
        if p[:1] == ['newmtl']: mat = p[1]
        elif p[:1] == ['Kd']: colors[mat] = tuple(map(float, p[1:4]))
    vs, ns, tris = [], [], {}
    for line in open(f'{KIT}/{name}.obj'):
        p = line.split()
        if p[:1] == ['v']: vs.append(tuple(map(float, p[1:4])))
        elif p[:1] == ['vn']: ns.append(tuple(map(float, p[1:4])))
        elif p[:1] == ['usemtl']: mat = p[1]
        elif p[:1] == ['f']:
            f = [c.split('/') for c in p[1:]]
            for i in range(1, len(f) - 1):
                t = [vs[int(f[j][0]) - 1] for j in (0, i, i + 1)]
                if len(f[0]) > 2 and f[0][2] and dot(cross(sub(t[1], t[0]), sub(t[2], t[0])), ns[int(f[0][2]) - 1]) < 0: t.reverse()
                tris.setdefault(mat, []).append(t)
    return tris, colors


def box(out, mat, x0, y0, z0, x1, y1, z1):
    a = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    for f in [(0, 3, 2, 1), (4, 5, 6, 7), (0, 4, 7, 3), (1, 2, 6, 5), (3, 7, 6, 2), (0, 1, 5, 4)]:
        out.setdefault(mat, []).extend([[a[f[0]], a[f[1]], a[f[2]]], [a[f[0]], a[f[2]], a[f[3]]]])


def tri(out, mat, *p): out.setdefault(mat, []).extend([list(p), [p[0], p[2], p[1]]])


def frame():
    m = {}
    box(m, 'gold', -.15, 0, 0, .15, .38, .03)
    m['photo'] = [[(-.12, .04, .032), (.12, .04, .032), (.12, .34, .032)], [(-.12, .04, .032), (.12, .34, .032), (-.12, .34, .032)]]
    return m


def fireplace():
    m = {}
    box(m, 'brick', -.45, 0, 0, -.28, .72, .28)
    box(m, 'brick', .28, 0, 0, .45, .72, .28)
    box(m, 'brick', -.45, .52, 0, .45, .72, .28)
    box(m, 'soot', -.28, 0, 0, .28, .52, .12)
    box(m, 'stone', -.5, 0, 0, .5, .03, .36)
    box(m, 'wood', -.52, .72, 0, .52, .78, .34)
    box(m, 'wood', -.2, .04, .14, .2, .1, .22)
    tri(m, 'flame', (-.16, .1, .18), (.16, .1, .18), (0, .42, .18))
    return m


def cat():
    m = {}
    box(m, 'fur', -.09, .1, -.2, .09, .28, .18)
    box(m, 'fur', -.1, .24, .12, .1, .42, .3)
    for x in (-.09, .05):
        for z in (-.2, .12): box(m, 'fur', x, 0, z, x + .05, .1, z + .06)
    box(m, 'fur', -.025, .26, -.26, .025, .46, -.2)
    for s in (-1, 1): tri(m, 'fur', (s * .1, .42, .2), (s * .03, .42, .2), (s * .08, .52, .2))
    for s in (-1, 1): box(m, 'dark', s * .05 - .018, .33, .3, s * .05 + .018, .37, .305)
    box(m, 'pink', -.015, .285, .3, .015, .31, .305)
    return m


EXTRAS = {'frame': frame, 'fireplace': fireplace, 'cat': cat}


def build(name):
    if name in EXTRAS: tris, colors = EXTRAS[name](), COLORS
    else: tris, colors = read_kit(name)
    if name == 'wallWindow': colors['_defaultMat'] = (.937, .89, .784)  # the kit's wall section, matched to the room's wall
    every = [v for ts in tris.values() for t in ts for v in t]
    mx, mz, my = (min(v[0] for v in every) + max(v[0] for v in every)) / 2, (min(v[2] for v in every) + max(v[2] for v in every)) / 2, min(v[1] for v in every)
    turn = 1 if name in EXTRAS else -1  # kit models face -z, and here a model's front is +z
    main = max((m for m in tris if m not in ('photo', 'glass')), key=lambda m: sum(map(area, tris[m])))
    family = FOLLOW.get(main, main)
    out, total = b'', 0
    body = b''
    for m, ts in tris.items():
        shade = -1 if m == 'photo' else max(1, min(127, round(100 * lum(colors[m]) / max(lum(colors[main]), .01)))) if FOLLOW.get(m, m) == family else 0
        c = colors.get(m, (.8, .8, .8))
        out += struct.pack('>IbH', (int(c[0] * 255) << 16) | (int(c[1] * 255) << 8) | int(c[2] * 255), shade, len(ts))
        total += len(ts)
        for t in ts:
            for v in t: body += struct.pack('>hhh', round(turn * (v[0] - mx) * 4096), round((v[1] - my) * 4096), round(turn * (v[2] - mz) * 4096))
    return struct.pack('>H', len(name)) + name.encode() + struct.pack('>HH', len(tris), total) + out + body, total


names = re.findall(r'\bg\(\w+, "(\w+)"', open('src/com/salagiochi/Room.java', encoding='utf-8').read())
assert len(names) == len(set(names)) and names
blobs = [build(n) for n in names]
with open(OUT, 'wb') as f:
    f.write(struct.pack('>I', len(names)))
    for blob, _ in blobs: f.write(blob)
print(len(names), 'models', sum(t for _, t in blobs), 'triangles', os.path.getsize(OUT), 'bytes')
