"""Reads Bedrock geometry and animations (with Molang) into the kit of nucleo.py."""
import json
import math
import re

from nucleo import Bone, Cube, Model

AXES = 3


# ---------------------------------------------------------------- molang

ALLOWED = {'math', 'sin', 'cos', 'abs', 'clamp', 'min', 'max', 'pow', 'sqrt', 'q', 'query', 'anim_time', 'floor', 'ceil', 'pi'}


class _Math:
    sin = staticmethod(lambda d: math.sin(math.radians(d)))
    cos = staticmethod(lambda d: math.cos(math.radians(d)))
    abs, pow, sqrt, floor, ceil, pi = abs, pow, math.sqrt, math.floor, math.ceil, math.pi
    min, max = min, max
    clamp = staticmethod(lambda v, a, b: max(a, min(b, v)))


_cache = {}


def molang(text, t):
    """Value of an expression at the time t. What depends on the live creature (its speed, for one) counts as zero."""
    if not isinstance(text, str):
        return float(text)
    code = _cache.get(text)
    if code is None:
        s = re.sub(r'q\.r\.[a-z_]+(\([^()]*\))?', '0', text.strip().lower())
        for word in re.findall(r'[a-z_]+', s):
            if word not in ALLOWED:
                raise ValueError('molang: ' + text)
        if not re.fullmatch(r'[a-z_0-9.+\-*/(), ]+', s):
            raise ValueError('molang: ' + text)
        s = re.sub(r'(?<![\w.])0+(?=\d)', '', re.sub(r'\b(q|query)\.anim_time\b', 'T', s))
        code = _cache[text] = compile(s, 'molang', 'eval')
    return float(eval(code, {'__builtins__': {}}, {'T': t, 'math': _Math}))


def vector(v, t):
    if isinstance(v, list):
        return tuple(molang(x, t) for x in v)
    return (molang(v, t),) * 3


def track(data, t):
    """A channel of a bone (constant, expression or keyframes) at the time t."""
    if not isinstance(data, dict):
        return vector(data, t)
    if 'post' in data or 'pre' in data or 'vector' in data:
        return vector(data.get('post', data.get('pre', data.get('vector'))), t)
    keys = sorted(((float(k), v) for k, v in data.items()), key=lambda k: k[0])

    def side(v, which):
        return vector(v.get(which, v.get('post', v.get('pre'))) if isinstance(v, dict) else v, t)

    if t <= keys[0][0]:
        return side(keys[0][1], 'pre')
    if t >= keys[-1][0]:
        return side(keys[-1][1], 'post')
    i = next(i for i in range(len(keys) - 1) if keys[i][0] <= t < keys[i + 1][0])
    f = (t - keys[i][0]) / (keys[i + 1][0] - keys[i][0])
    a, b = side(keys[i][1], 'post'), side(keys[i + 1][1], 'pre')
    if any(isinstance(keys[j][1], dict) and keys[j][1].get('lerp_mode') == 'catmullrom' for j in (i, i + 1)):
        p, n = side(keys[max(0, i - 1)][1], 'post'), side(keys[min(len(keys) - 1, i + 2)][1], 'pre')
        return tuple(.5 * (2 * a[k] + (b[k] - p[k]) * f + (2 * p[k] - 5 * a[k] + 4 * b[k] - n[k]) * f * f + (3 * a[k] - p[k] - 3 * b[k] + n[k]) * f ** 3)
                     for k in range(3))
    return tuple(a[k] + (b[k] - a[k]) * f for k in range(3))


# ---------------------------------------------------------------- animations

class Clips:
    """The animations of one creature. A pose maps a bone to (rotation, position, scale) in the kit's space."""

    def __init__(self, path):
        with open(path, encoding='utf-8') as f:
            self.data = {k.split('.')[-1].strip(): v for k, v in json.load(f)['animations'].items()}

    def pose(self, name, t):
        a = self.data[name]
        length = a.get('animation_length')
        if length:
            t = t % length if a.get('loop') is True else min(t, length)
        out = {}
        for bone, channels in a.get('bones', {}).items():
            r = track(channels['rotation'], t) if 'rotation' in channels else (0, 0, 0)
            p = track(channels['position'], t) if 'position' in channels else (0, 0, 0)
            s = track(channels['scale'], t) if 'scale' in channels else (1, 1, 1)
            out[bone] = ((-r[0], -r[1], r[2]), (-p[0], p[1], p[2]), s)
        return out


# ---------------------------------------------------------------- geometry

def box(u, v, size, mirror):
    """Box layout as one (x, y, width, height) per face; a negative size reads the texture backwards."""
    x, y, z = size
    faces = {'east': (u, v + z, z, y), 'north': (u + z, v + z, x, y), 'west': (u + z + x, v + z, z, y), 'south': (u + 2 * z + x, v + z, x, y),
             'up': (u + z, v, x, z), 'down': (u + z + x, v + z, x, -z)}
    if mirror:
        faces['east'], faces['west'] = faces['west'], faces['east']
        faces = {f: (a + w, b, -w, h) for f, (a, b, w, h) in faces.items()}
    return faces


def load_geo(path, name):
    """The geometry as a Model, every face with its own piece of the texture."""
    with open(path, encoding='utf-8') as f:
        g = json.load(f)['minecraft:geometry'][0]
    m = Model(name, 1)
    m.width, m.height = g['description']['texture_width'], g['description']['texture_height']
    for b in g['bones']:
        p, r = b.get('pivot', (0, 0, 0)), b.get('rotation', (0, 0, 0))
        bone = m.bones[b['name']] = Bone(b['name'], b.get('parent'), (-p[0], p[1], p[2]), (-r[0], -r[1], r[2]))
        for c in b.get('cubes', []):
            o, s = c['origin'], c['size']
            q, a = c.get('pivot', (0, 0, 0)), c.get('rotation', (0, 0, 0))
            cube = Cube((-o[0] - s[0], o[1], o[2]), s, 'original', (-a[0], -a[1], a[2]), (-q[0], q[1], q[2]))
            cube.inflate = c.get('inflate', 0)
            if isinstance(c['uv'], dict):
                cube.uv = {f: tuple(v['uv']) + tuple(v['uv_size']) for f, v in c['uv'].items()}
            else:
                cube.uv = box(*c['uv'], s, c.get('mirror', b.get('mirror', False)))
            bone.cubes.append(cube)
    return m
