"""Draws the companions without the game. Usage: <python with numpy> arte/desenhar.py <output folder> [name ...]"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nucleo import FACES, add, apply, around, compose, mat_rot, mul, png  # noqa: E402

# The two lights the game puts on entities and a softer one from the front, so that the drawings are easy to read.
LIGHTS = np.array(((.16, .81, -.57), (-.16, .81, .57), (.55, .2, -.8)))
GREEN = (146, 182, 142)


def draw(m, pose, yaw, pitch, scale, w, h, center, hidden=(), tint=(200, 50, 45), background=GREEN, night=1.0, blend=False):
    """Both sides of every face are drawn, as GeckoLib does. The tint goes on the collar."""
    img = np.empty((h, w, 3))
    img[:] = background
    deep = np.full((h, w), -1e9)
    view = mat_rot(pitch, 0, 0), (0, 0, 0)
    view = compose(view, (mat_rot(0, yaw, 0), (0, 0, 0)))
    world = m.transforms(pose)
    tex = np.asarray(m.tex, dtype=float)
    glow = np.asarray(m.glow, dtype=float) if getattr(m, 'glow', None) is not None else np.zeros_like(tex)

    def skip(b):
        while b:
            if b in hidden:
                return True
            b = m.bones[b].parent
        return False

    for b in m.bones.values():
        if skip(b.name) or not b.cubes:
            continue
        color = np.array(tint) / 255 if b.name == 'coleira' else 1
        for c in b.cubes:
            t = compose(world[b.name], around(mat_rot(*c.rot), c.pivot))
            for f, (x0, y0, tw, th) in c.uv.items():
                if not tw or not th:
                    continue
                a, u, v, normal = FACES[f]
                p = []
                for q in (a, u, v):
                    q = apply(view, add(apply(t, c.corner(q)), (-center[0], -center[1], -center[2])))
                    p.append((w / 2 - q[0] * scale, h / 2 - q[1] * scale, -q[2]))
                (ax, ay, az), (ux, uy, uz), (vx, vy, vz) = p
                e1, e2 = (ux - ax, uy - ay, uz - az), (vx - ax, vy - ay, vz - az)
                det = e1[0] * e2[1] - e1[1] * e2[0]
                if abs(det) < 1e-6:
                    continue
                xs, ys = (ax, ux, vx, ux + vx - ax), (ay, uy, vy, uy + vy - ay)
                l, r = max(0, math.floor(min(xs))), min(w, math.ceil(max(xs)) + 1)
                o, d = max(0, math.floor(min(ys))), min(h, math.ceil(max(ys)) + 1)
                if l >= r or o >= d:
                    continue
                gy, gx = np.mgrid[o:d, l:r]
                dx, dy = gx + .5 - ax, gy + .5 - ay
                s, k = (dx * e2[1] - dy * e2[0]) / det, (dy * e1[0] - dx * e1[1]) / det
                z = az + s * e1[2] + k * e2[2]
                ok = (s >= 0) & (k >= 0) & (s < 1) & (k < 1) & (z > deep[o:d, l:r])
                if not ok.any():
                    continue
                tx = np.clip(np.floor(x0 + s * tw).astype(int), 0, tex.shape[1] - 1)
                ty = np.clip(np.floor(y0 + k * th).astype(int), 0, tex.shape[0] - 1)
                texel, shine = tex[ty, tx], glow[ty, tx]
                ok &= texel[..., 3] >= 25
                n = np.array(mul(t[0], normal))
                n = n / (np.linalg.norm(n) or 1)
                light = min(1.0, .66 + .5 * np.maximum(0, LIGHTS @ n).sum()) * night
                out = np.where(shine[..., 3:] > 0, np.maximum(shine[..., :3], texel[..., :3] * light), texel[..., :3] * light * color)
                area = img[o:d, l:r]
                if blend:
                    fade = texel[..., 3:] / 255
                    out = area * (1 - fade) + out * fade
                else:
                    deep[o:d, l:r][ok] = z[ok]
                area[ok] = out[ok]
    return img


def shrink(img, f):
    h, w = img.shape[0] // f, img.shape[1] // f
    return img[:h * f, :w * f].reshape(h, f, w, f, 3).mean(axis=(1, 3))


def grid(images, columns):
    h, w = images[0].shape[:2]
    blank = np.empty((h, w, 3))
    blank[:] = GREEN
    images = images + [blank] * (-len(images) % columns)
    return np.concatenate([np.concatenate(images[i:i + columns], axis=1) for i in range(0, len(images), columns)])


def save(path, img):
    img = np.clip(img, 0, 255).astype(int)
    with open(path, 'wb') as f:
        f.write(png([[(*p, 255) for p in row] for row in img.tolist()]))


# ---------------------------------------------------------------- sheets

BARE = ('sela', 'coleira', 'medalha')


def rider(m, scale):
    """Adds a plain player sitting where the game puts one, to check the saddle. Returns the bones to hide when not wanted."""
    from nucleo import Bone, Cube
    y, z = m.seat
    unit = .9375 / scale  # the game draws players a little smaller than their pixels
    hips = (0, y - .6 * 16 / scale - .04 * 16 / scale + 12 * unit, z)
    m.bones['cavaleiro'] = Bone('cavaleiro', None, hips, (0, 0, 0))
    skin, shirt, trousers = (198, 146, 112, 255), (64, 132, 150, 255), (62, 62, 120, 255)
    row = len(m.tex)
    m.tex = [list(r) for r in m.tex] + [[skin] * m.width, [shirt] * m.width, [trousers] * m.width]
    if m.glow:
        m.glow = [list(r) for r in m.glow] + [[(0, 0, 0, 0)] * m.width] * 3

    def limb(o, s, color, rot=(0, 0, 0), pivot=None):
        c = Cube(tuple(hips[i] + o[i] * unit for i in range(3)), tuple(v * unit for v in s), 'cavaleiro', rot,
                 tuple(hips[i] + pivot[i] * unit for i in range(3)) if pivot else None)
        c.uv = {f: (0, row + color, 1, 1) for f in FACES}
        m.bones['cavaleiro'].cubes.append(c)

    limb((-4, 0, -2), (8, 12, 4), 1)
    limb((-4, 12, -4), (8, 8, 8), 0)
    for s in (-1, 1):
        limb((1.9 * s - 2, -12, -2), (4, 12, 4), 2, (81, -18 * s, 0), (1.9 * s, 0, 0))
        limb((6 * s - 2, 0, -2), (4, 12, 4), 0, (36, 0, 0), (6 * s, 10, 0))


def frame_of(m, pose, yaw, pitch, hidden):
    """Middle of what is seen and its half sizes, in units of the model."""
    view = compose((mat_rot(pitch, 0, 0), (0, 0, 0)), (mat_rot(0, yaw, 0), (0, 0, 0)))
    world, pts = m.transforms(pose), []

    def seen(b):
        while b:
            if b in hidden:
                return False
            b = m.bones[b].parent
        return True

    for b in m.bones.values():
        if seen(b.name):
            for c in b.cubes:
                t = compose(world[b.name], around(mat_rot(*c.rot), c.pivot))
                pts += [apply(view, apply(t, c.corner((x, y, z)))) for x in (0, 1) for y in (0, 1) for z in (0, 1)]
    pts = np.array(pts)
    lo, hi = pts.min(axis=0), pts.max(axis=0)
    back = np.array(view[0]).T @ ((lo + hi) / 2)
    return tuple(back), (hi - lo)[0] / 2, (hi - lo)[1] / 2


def shot(m, pose, yaw, pitch, size, hidden=BARE, scale=None, center=None, **more):
    """One picture that fits what it shows, or at a fixed scale if given."""
    middle, w, h = frame_of(m, pose, yaw, pitch, hidden)
    scale = scale or size * .46 / max(w, h)
    return shrink(draw(m, pose, yaw, pitch, scale * 2, size * 2, size * 2, center or middle, hidden, **more), 2)


def sheet(name, m, scale, cell=480):
    a = lambda n, f: m.pose(n, m.anims[n]['len'] * f)
    if name == 'alvorada':
        disc, plain = m.pose('disco', .7), a
        a = lambda n, f: {**disc, **plain(n, f)}
    ride = hasattr(m, 'seat')
    if ride:
        rider(m, scale)
    bare, worn = BARE + ('cavaleiro',), ('sela', 'cavaleiro')
    head = apply(m.transforms(a('parado', 0))['cabeca'], m.bones['cabeca'].pivot)
    out = [shot(m, a('parado', 0), 35, 14, cell, bare), shot(m, a('parado', 0), 90, 4, cell, bare),
           shot(m, a('andar', .1), 75, 8, cell, bare), shot(m, a('correr', .3), 75, 8, cell, bare),
           shot(m, a('sentado', 0), 38, 12, cell, bare)]
    close = add(head, (0, 2, -3))
    size = 30 if ride or name == 'alvorada' else 22
    out.append(shot(m, a('parado', 0), 25, 8, cell, worn, cell / size, close, tint=(60, 110, 210)))
    if ride:
        out += [shot(m, a('parado', 0), 50, 20, cell, ('cavaleiro',)), shot(m, a('parado', 0), 70, 8, cell, ())]
    else:
        out += [shot(m, a('sentado', 0), 90, 4, cell, worn), shot(m, a('parado', 0), 150, 18, cell, worn)]
    return grid(out, 4)


def main(out, names):
    import alvorada
    import gerar
    os.makedirs(out, exist_ok=True)
    pets = gerar.everything()
    cell = 620
    row = []
    for name, (m, scale) in pets.items():
        if names and name not in names:
            continue
        pose = {**m.pose('parado', 0), **(m.pose('disco', .7) if name == 'alvorada' else {})}
        row.append((shot(m, pose, 35, 12, cell), shot(m, pose, 35, 12, cell, scale=cell / 82 * scale)))
        save(os.path.join(out, name + '.png'), sheet(name, m, scale))
        print(name, flush=True)
    if not names:
        w = cell - 40
        save(os.path.join(out, 'folha.png'), np.concatenate([np.concatenate([r[k][:, 20:20 + w] for r in row], axis=1) for k in (0, 1)]))
        sword, shield = alvorada.espada()[0], alvorada.escudo()[0]
        save(os.path.join(out, 'espada-e-escudo.png'), grid([shot(sword, None, 50, 30, cell, ()), shot(shield, None, 20, 12, cell, (), blend=True)], 2))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2:])
