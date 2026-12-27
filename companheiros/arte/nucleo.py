"""Small modeling kit for the companions: bones and cubes, texture atlas, leg kinematics and GeckoLib export.

Everything here lives in GeckoLib's baked space: right-handed, y up, the animal looks at -z, 16 units per block,
rotations in degrees applied as Rz * Ry * Rx. The Bedrock mirroring happens only on export.
"""
import json
import math
import struct
import zlib

DENSITY = 2  # texels per unit


# ---------------------------------------------------------------- math

def mat_rot(rx, ry, rz):
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    ca, sa, cb, sb, cc, sc = math.cos(a), math.sin(a), math.cos(b), math.sin(b), math.cos(c), math.sin(c)
    return ((cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa),
            (sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa),
            (-sb, cb * sa, cb * ca))


def mul(m, v):
    return tuple(m[i][0] * v[0] + m[i][1] * v[1] + m[i][2] * v[2] for i in range(3))


def matmul(a, b):
    return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def add(a, b):
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def sub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


ID = ((1, 0, 0), (0, 1, 0), (0, 0, 1))


def around(m, pivot):
    """Rotation m about a pivot, as (matrix, translation)."""
    return m, sub(pivot, mul(m, pivot))


def compose(a, b):
    return matmul(a[0], b[0]), add(mul(a[0], b[1]), a[1])


def apply(t, p):
    return add(mul(t[0], p), t[1])


# ---------------------------------------------------------------- color

def rgb(h):
    return (int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def shade(c, k):
    return tuple(v * k for v in c)


def hash3(x, y, z, seed=0):
    n = (x * 374761393 + y * 668265263 + z * 2147483647 + seed * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 16)) * 2654435761) & 0xFFFFFFFF
    return (n ^ (n >> 15)) / 4294967295.0


def noise(p, scale, seed=0):
    x, y, z = p[0] / scale + 100, p[1] / scale + 100, p[2] / scale + 100
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - ix, y - iy, z - iz
    fx, fy, fz = (f * f * (3 - 2 * f) for f in (fx, fy, fz))
    r = 0.0
    for dx, wx in ((0, 1 - fx), (1, fx)):
        for dy, wy in ((0, 1 - fy), (1, fy)):
            for dz, wz in ((0, 1 - fz), (1, fz)):
                r += wx * wy * wz * hash3(ix + dx, iy + dy, iz + dz, seed)
    return r


def smooth(a, b, v):
    t = max(0.0, min(1.0, (v - a) / (b - a)))
    return t * t * (3 - 2 * t)


# ---------------------------------------------------------------- model

# Corner of u=0,v=0, then the ends of the u and v axes, as (x, y, z) picks of the min (0) or max (1) corner.
FACES = {
    'west': ((0, 1, 0), (0, 1, 1), (0, 0, 0), (-1, 0, 0)),
    'east': ((1, 1, 1), (1, 1, 0), (1, 0, 1), (1, 0, 0)),
    'north': ((1, 1, 0), (0, 1, 0), (1, 0, 0), (0, 0, -1)),
    'south': ((0, 1, 1), (1, 1, 1), (0, 0, 1), (0, 0, 1)),
    'up': ((1, 1, 1), (0, 1, 1), (1, 1, 0), (0, 1, 0)),
    'down': ((1, 0, 0), (0, 0, 0), (1, 0, 1), (0, -1, 0)),
}


class Cube:
    def __init__(self, o, s, part, rot=(0, 0, 0), pivot=None):
        self.o, self.s, self.part, self.rot = tuple(o), tuple(s), part, tuple(rot)
        self.pivot = tuple(pivot) if pivot else tuple(o[i] + s[i] / 2 for i in range(3))
        self.uv, self.inflate = {}, 0

    def face_size(self, face):
        sx, sy, sz = self.s
        return {'west': (sz, sy), 'east': (sz, sy), 'north': (sx, sy), 'south': (sx, sy), 'up': (sx, sz), 'down': (sx, sz)}[face]

    def corner(self, pick):
        return tuple(self.o[i] - self.inflate + (self.s[i] + 2 * self.inflate) * pick[i] for i in range(3))


class Bone:
    def __init__(self, name, parent, pivot, rot):
        self.name, self.parent, self.pivot, self.rot, self.cubes = name, parent, tuple(pivot), tuple(rot), []


class Model:
    def __init__(self, name, density=DENSITY):
        self.name, self.density, self.bones, self.anims, self.legs = name, density, {}, {}, None
        self.gait_speed = {}

    def bone(self, name, parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)):
        self.bones[name] = Bone(name, parent, pivot, rot)
        return name

    def cube(self, bone, o, s, part, rot=(0, 0, 0), pivot=None):
        self.bones[bone].cubes.append(Cube(o, s, part, rot, pivot))

    def centered(self, bone, c, s, part, rot=(0, 0, 0), pivot=None):
        self.cube(bone, tuple(c[i] - s[i] / 2 for i in range(3)), s, part, rot, pivot)

    def pair(self, bone, o, s, part, rot=(0, 0, 0), pivot=None):
        """The cube and its mirror image, both on the same bone."""
        self.cube(bone, o, s, part, rot, pivot)
        self.cube(bone, (-o[0] - s[0], o[1], o[2]), s, part, (rot[0], -rot[1], -rot[2]),
                  (-pivot[0], pivot[1], pivot[2]) if pivot else None)

    def transforms(self, pose=None):
        """World transform of every bone; pose maps a bone to (rotation, position[, scale]) added to its rest state."""
        pose, out = pose or {}, {}

        def of(name):
            if name in out:
                return out[name]
            b = self.bones[name]
            r, t, *k = pose.get(name, ((0, 0, 0), (0, 0, 0)))
            turn = mat_rot(*add(b.rot, r))
            if k:
                turn = tuple(tuple(turn[i][j] * k[0][j] for j in range(3)) for i in range(3))
            local = around(turn, b.pivot)
            local = (local[0], add(local[1], t))
            out[name] = compose(of(b.parent), local) if b.parent else local
            return out[name]

        for name in self.bones:
            of(name)
        return out

    # ------------------------------------------------------------ texture

    def layout(self):
        """Shelf packing of every face; the texture is square and a power of two."""
        rects = []
        for b in self.bones.values():
            for c in b.cubes:
                for f in FACES:
                    w, h = c.face_size(f)
                    rects.append((max(1, round(h * self.density)), max(1, round(w * self.density)), c, f))
        rects.sort(key=lambda r: (-r[0], -r[1]))
        size = 32
        while True:
            x = y = row = 0
            ok = True
            for h, w, c, f in rects:
                if x + w > size:
                    x, y, row = 0, y + row, 0
                if y + h > size or w > size:
                    ok = False
                    break
                c.uv[f] = (x, y, w, h)
                x += w
                row = max(row, h)
            if ok:
                break
            size *= 2
        self.width = self.height = size

    def paint(self, painter):
        """painter(part, local, world, normal, face) returns a color, or (color, glow), or None for a hole."""
        self.layout()
        n = self.width
        self.tex = [[(0, 0, 0, 0)] * n for _ in range(n)]
        self.glow = [[(0, 0, 0, 0)] * n for _ in range(n)]
        self.has_glow = False
        world = self.transforms()
        for b in self.bones.values():
            for c in b.cubes:
                t = compose(world[b.name], around(mat_rot(*c.rot), c.pivot))
                for f, (a, u, v, normal) in FACES.items():
                    x0, y0, w, h = c.uv[f]
                    pa, pu, pv = c.corner(a), c.corner(u), c.corner(v)
                    wn = mul(t[0], normal)
                    for j in range(h):
                        for i in range(w):
                            s, r = (i + .5) / w, (j + .5) / h
                            p = tuple(pa[k] + s * (pu[k] - pa[k]) + r * (pv[k] - pa[k]) for k in range(3))
                            out = painter(c.part, p, apply(t, p), wn, f)
                            if out is None:
                                continue
                            glow = None
                            if len(out) == 2:
                                out, glow = out
                            alpha = out[3] if len(out) == 4 else 255
                            self.tex[y0 + j][x0 + i] = tuple(max(0, min(255, round(k))) for k in out[:3]) + (alpha,)
                            if glow:
                                self.has_glow = True
                                self.glow[y0 + j][x0 + i] = tuple(max(0, min(255, round(k))) for k in glow[:3]) + (255,)

    # ------------------------------------------------------------ export

    def geo(self):
        def r(v):
            v = round(v, 4)
            return int(v) if v == int(v) else v

        bones = []
        for b in self.bones.values():
            j = {'name': b.name}
            if b.parent:
                j['parent'] = b.parent
            j['pivot'] = [r(-b.pivot[0]), r(b.pivot[1]), r(b.pivot[2])]
            if any(b.rot):
                j['rotation'] = [r(-b.rot[0]), r(-b.rot[1]), r(b.rot[2])]
            cubes = []
            for c in b.cubes:
                k = {'origin': [r(-c.o[0] - c.s[0]), r(c.o[1]), r(c.o[2])], 'size': [r(v) for v in c.s]}
                if any(c.rot):
                    k['pivot'] = [r(-c.pivot[0]), r(c.pivot[1]), r(c.pivot[2])]
                    k['rotation'] = [r(-c.rot[0]), r(-c.rot[1]), r(c.rot[2])]
                if c.inflate:
                    k['inflate'] = r(c.inflate)
                k['uv'] = {f: {'uv': list(c.uv[f][:2]), 'uv_size': list(c.uv[f][2:])} for f in FACES if f in c.uv}
                cubes.append(k)
            if cubes:
                j['cubes'] = cubes
            bones.append(j)
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + self.name, 'texture_width': self.width, 'texture_height': self.height,
                            'visible_bounds_width': 4, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]},
            'bones': bones}]}

    def animation(self):
        def key(t):
            return ('%.4f' % t).rstrip('0').rstrip('.') if t else '0.0'

        def r(v):
            v = round(v, 3)
            return 0 if v == 0 else v

        out = {}
        for name, a in self.anims.items():
            bones = {}
            for bone, tracks in a['bones'].items():
                j = {}
                if 'rot' in tracks:
                    j['rotation'] = {key(t): [r(-v[0]), r(-v[1]), r(v[2])] for t, v in tracks['rot']}
                if 'pos' in tracks:
                    j['position'] = {key(t): [r(-v[0]), r(v[1]), r(v[2])] for t, v in tracks['pos']}
                if 'scale' in tracks:
                    j['scale'] = {key(t): [r(k) for k in v] for t, v in tracks['scale']}
                bones[bone] = j
            out[name] = {'loop': a['loop'], 'animation_length': round(a['len'], 4), 'bones': bones}
        return {'format_version': '1.8.0', 'animations': out}

    def pose(self, anim, time):
        """The pose of an animation at a moment, for the drawings."""
        a, out = self.anims[anim], {}
        time = time % a['len'] if a['loop'] is True else min(time, a['len'])

        def at(track, still=(0, 0, 0)):
            if not track:
                return still
            before = track[0]
            for k in track:
                if k[0] >= time:
                    span = k[0] - before[0]
                    f = (time - before[0]) / span if span else 1
                    return tuple(before[1][i] + (k[1][i] - before[1][i]) * f for i in range(3))
                before = k
            return before[1]

        for bone, tracks in a['bones'].items():
            out[bone] = (at(tracks.get('rot')), at(tracks.get('pos')), at(tracks.get('scale'), (1, 1, 1)))
        return out


# ---------------------------------------------------------------- png

def png(pixels):
    # GeckoLib takes for glowing every texel of a mask that is not zero, even a transparent one that kept a color.
    pixels = [[p if p[3] else (0, 0, 0, 0) for p in row] for row in pixels]
    h, w = len(pixels), len(pixels[0])
    raw = b''.join(b'\0' + b''.join(struct.pack('4B', *p) for p in row) for row in pixels)

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data))

    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>2I5B', w, h, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')


def read_png(path):
    """Rows of RGBA pixels of a palette, grey or color PNG that is not interlaced."""
    with open(path, 'rb') as f:
        data = f.read()
    at, body, info = 8, b'', {}
    while at < len(data):
        n = struct.unpack('>I', data[at:at + 4])[0]
        tag, chunk = data[at + 4:at + 8], data[at + 8:at + 8 + n]
        if tag == b'IDAT':
            body += chunk
        else:
            info[tag] = chunk
        at += 12 + n
    w, h, depth, kind, _, _, interlaced = struct.unpack('>2I5B', info[b'IHDR'])
    assert not interlaced and depth <= 8, path
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[kind]
    raw, line, step = zlib.decompress(body), (w * channels * depth + 7) // 8, max(1, channels * depth // 8)
    rows, before = [], bytearray(line)
    for y in range(h):
        start = y * (line + 1)
        how, now = raw[start], bytearray(raw[start + 1:start + 1 + line])
        for i in range(line):
            a, b, c = now[i - step] if i >= step else 0, before[i], before[i - step] if i >= step else 0
            p = a + b - c
            paeth = min((a, b, c), key=lambda v: abs(p - v))
            now[i] = (now[i] + (0, a, b, (a + b) // 2, paeth)[how]) & 255
        before = now
        values = [now[i * depth // 8] >> (8 - depth - i * depth % 8) & (1 << depth) - 1 for i in range(w * channels)]
        if kind == 3:
            pal, alpha = info[b'PLTE'], info.get(b'tRNS', b'')
            rows.append([(*pal[3 * v:3 * v + 3], alpha[v] if v < len(alpha) else 255) for v in values])
        else:
            values = [v * 255 // ((1 << depth) - 1) for v in values]
            px = [values[i:i + channels] for i in range(0, len(values), channels)]
            rows.append([(q[0], q[0], q[0], q[1] if channels == 2 else 255) if channels < 3 else (*q[:3], q[3] if channels == 4 else 255) for q in px])
    return rows


def dump(path, data):
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, separators=(',', ':'))
        f.write('\n')


# ---------------------------------------------------------------- legs and gaits

class Legs:
    """Two-piece front legs and three-piece hind legs. Angles are absolute, positive swings the foot forward."""

    def __init__(self, m, front, hind, front_hip, hind_hip, front_rest=(-10, 5), hind_rest=(26, -42, 4)):
        self.m, self.front, self.hind, self.front_rest, self.hind_rest = m, front, hind, front_rest, hind_rest
        self.front_y = sum(l * math.cos(math.radians(a)) for l, a in zip(front, front_rest))
        self.hind_y = sum(l * math.cos(math.radians(a)) for l, a in zip(hind, hind_rest))
        self.front_hip, self.hind_hip = front_hip, hind_hip  # (x, z)
        for side, s in (('e', 1), ('d', -1)):
            y = self.front_y
            m.bone('braco_' + side, 'raiz', (s * front_hip[0], y, front_hip[1]), (front_rest[0], 0, 0))
            m.bone('antebraco_' + side, 'braco_' + side, (s * front_hip[0], y - front[0], front_hip[1]), (front_rest[1] - front_rest[0], 0, 0))
            y = self.hind_y
            m.bone('coxa_' + side, 'raiz', (s * hind_hip[0], y, hind_hip[1]), (hind_rest[0], 0, 0))
            m.bone('canela_' + side, 'coxa_' + side, (s * hind_hip[0], y - hind[0], hind_hip[1]), (hind_rest[1] - hind_rest[0], 0, 0))
            m.bone('pe_' + side, 'canela_' + side, (s * hind_hip[0], y - hind[0] - hind[1], hind_hip[1]), (hind_rest[2] - hind_rest[1], 0, 0))

    def skin(self, front_w, hind_w, paw, part='perna'):
        """Widths as (x, z) per piece; paw is (width, height, length)."""
        m = self.m
        for side, s in (('e', 1), ('d', -1)):
            x, z = s * self.front_hip[0], self.front_hip[1]
            y = self.front_y
            for bone, length, (w, d), over in (('braco_', self.front[0], front_w[0], 1.5), ('antebraco_', self.front[1], front_w[1], .5)):
                m.cube(bone + side, (x - w / 2, y - length, z - d / 2), (w, length + over, d), part)
                y -= length
            m.cube('antebraco_' + side, (x - paw[0] / 2, y, z - paw[2] / 2 - 1), paw, 'pata', (-self.front_rest[1], 0, 0), (x, y, z))
            x, z = s * self.hind_hip[0], self.hind_hip[1]
            y = self.hind_y
            for bone, length, (w, d), over in (('coxa_', self.hind[0], hind_w[0], 2), ('canela_', self.hind[1], hind_w[1], .5), ('pe_', self.hind[2], hind_w[2], .5)):
                m.cube(bone + side, (x - w / 2, y - length, z - d / 2), (w, length + over, d), part)
                y -= length
            m.cube('pe_' + side, (x - paw[0] / 2, y, z - paw[2] / 2 - 1), paw, 'pata', (-self.hind_rest[2], 0, 0), (x, y, z))

    @staticmethod
    def reach(a, b, z, down, knee_forward):
        """Absolute angles of two pieces that end at (z forward, down)."""
        d = max(abs(a - b) + .01, min(a + b - .01, math.hypot(z, down)))
        line = math.degrees(math.atan2(z, down))
        inner = math.degrees(math.acos((a * a + d * d - b * b) / (2 * a * d)))
        first = line + (inner if knee_forward else -inner)
        kz, kd = a * math.sin(math.radians(first)), a * math.cos(math.radians(first))
        k = d / max(.001, math.hypot(z, down))
        return first, math.degrees(math.atan2(z * k - kz, down * k - kd))

    def foot(self, phase, stride, lift, stance):
        """Foot offset (forward, up) over a cycle: on the ground it slides back at an even pace."""
        phase %= 1
        if phase < stance:
            return stride * (.5 - phase / stance), 0
        t = (phase - stance) / (1 - stance)
        return stride * (-.5 + (t * t * (3 - 2 * t))), lift * math.sin(math.pi * t)

    def gait(self, name, seconds, stride, lift, stance, phases, body, samples=16, crouch=0.0):
        """phases: front left, front right, hind left, hind right. body(phase) gives extra tracks per bone."""
        tracks = {}

        def put(bone, kind, t, v):
            tracks.setdefault(bone, {}).setdefault(kind, []).append((t, v))

        fz = sum(l * math.sin(math.radians(a)) for l, a in zip(self.front, self.front_rest))
        hz = sum(l * math.sin(math.radians(a)) for l, a in zip(self.hind[:2], self.hind_rest[:2]))
        hd = sum(l * math.cos(math.radians(a)) for l, a in zip(self.hind[:2], self.hind_rest[:2]))
        for i in range(samples + 1):
            p, t = i / samples, seconds * i / samples
            for side, off in (('e', phases[0]), ('d', phases[1])):
                z, up = self.foot(p + off, stride, lift, stance)
                a, b = self.reach(self.front[0], self.front[1], fz + z, self.front_y - crouch - up, False)
                put('braco_' + side, 'rot', t, (a - self.front_rest[0], 0, 0))
                put('antebraco_' + side, 'rot', t, (b - a - (self.front_rest[1] - self.front_rest[0]), 0, 0))
            for side, off in (('e', phases[2]), ('d', phases[3])):
                z, up = self.foot(p + off, stride, lift, stance)
                roll = self.hind_rest[2] - 34 * up / max(lift, .01) - 10 * max(0, -z / stride)
                m = self.hind[2]
                rest_m = math.radians(self.hind_rest[2])
                dz, dy = m * (math.sin(rest_m) - math.sin(math.radians(roll))), m * (math.cos(rest_m) - math.cos(math.radians(roll)))
                a, b = self.reach(self.hind[0], self.hind[1], hz + z + dz, hd - crouch - up + dy, True)
                put('coxa_' + side, 'rot', t, (a - self.hind_rest[0], 0, 0))
                put('canela_' + side, 'rot', t, (b - a - (self.hind_rest[1] - self.hind_rest[0]), 0, 0))
                put('pe_' + side, 'rot', t, (roll - b - (self.hind_rest[2] - self.hind_rest[1]), 0, 0))
            for side in 'ed' if crouch else '':
                put('braco_' + side, 'pos', t, (0, -crouch, 0))
                put('coxa_' + side, 'pos', t, (0, -crouch, 0))
            for bone, (rot, pos) in body(p).items():
                if rot:
                    put(bone, 'rot', t, rot)
                if pos:
                    put(bone, 'pos', t, (pos[0], pos[1] - (crouch if bone == 'corpo' else 0), pos[2]))
        self.m.anims[name] = {'len': seconds, 'loop': True, 'bones': tracks}
        self.m.gait_speed[name] = stride / (stance * seconds) / 16  # blocks per second at normal playback

    def sit(self, name, extra, thigh=72, shin=-58, paw_half=1.2):
        """The haunches come down and the front stays up; the body turns about the shoulders."""
        t, s, f = self.hind
        hip = t * math.cos(math.radians(thigh)) + s * math.cos(math.radians(shin)) + paw_half
        drop = self.hind_y - hip
        shoulder = self.m.bones['corpo'].pivot
        dy, dz = self.hind_y - shoulder[1], self.hind_hip[1] - shoulder[2]
        radius, rest = math.hypot(dy, dz), math.atan2(dy, dz)
        lean = rest - math.asin(max(-1, (hip - shoulder[1]) / radius))
        hip_z = shoulder[2] + radius * math.cos(rest - lean)
        lean = math.degrees(lean)
        pose = {'corpo': ((lean, 0, 0), None)}
        for side, x in (('e', 1), ('d', -1)):
            pose['coxa_' + side] = ((thigh - self.hind_rest[0], -x * 14, 0), (0, -drop, hip_z - self.hind_hip[1]))
            pose['canela_' + side] = ((shin - thigh - (self.hind_rest[1] - self.hind_rest[0]), 0, 0), None)
            pose['pe_' + side] = ((88 - shin - (self.hind_rest[2] - self.hind_rest[1]), 0, 0), None)
        for bone, (rot, pos) in extra(lean).items():
            pose[bone] = (rot, pos)
        self.sitting = pose
        return pose
