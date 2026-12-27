"""The guardian wolf with the sun disc, its swords and its shield. Shapes, colors and movements are our own, drawn from scratch:
no file of any game was used."""
import math

import chefe
from nucleo import Legs, Model, hash3, mix, noise, rgb, shade, smooth
from rig import GALLOP, WALK, wave


def fur(c, w, seed=0, amount=.13):
    """Locks of hair: noise stretched along the body, plus a little grain."""
    k = noise((w[0], w[1] * .8, w[2] * .45), 1.7, seed) - .5
    g = hash3(int(w[0] * 2 + 200), int(w[1] * 2 + 200), int(w[2] * 2 + 200), seed) - .5
    return shade(c, 1 + amount * 1.5 * k + amount * .5 * g)


def frame(m, body_pivot, neck, neck_tilt, head, tail, tail_tilt, tail_steps):
    """The bones every companion shares. neck and head are pivots; tail is a pivot plus piece lengths."""
    m.bone('raiz')
    m.bone('corpo', 'raiz', body_pivot)
    m.bone('pescoco', 'corpo', neck, (neck_tilt, 0, 0))
    m.bone('cabeca', 'pescoco', head, (-neck_tilt, 0, 0))
    m.bone('mandibula', 'cabeca', (head[0], head[1] + .6, head[2] - 2))
    parent, (x, y, z) = 'corpo', tail
    for i, length in enumerate(tail_steps):
        name = 'cauda%d' % (i + 1)
        m.bone(name, parent, (x, y, z), (tail_tilt[i], 0, 0))
        parent, z = name, z + length


def ears(m, pivot, rot):
    for side, s in (('e', 1), ('d', -1)):
        m.bone('orelha_' + side, 'cabeca', (s * pivot[0], pivot[1], pivot[2]), (rot[0], s * rot[1], s * rot[2]))


def ear(m, o, s, part):
    """One piece on both ears; o is for the left one."""
    m.cube('orelha_e', o, s, part)
    m.cube('orelha_d', (-o[0] - s[0], o[1], o[2]), s, part)


def tails(m):
    return [b for b in m.bones if b.startswith('cauda')]


def moves(m, legs, walk, run, sit, tail_sit, tail_wag=7, head_sit=0.0, extra_idle=None, extra_sit=None):
    """walk and run: (seconds, stride, lift). sit: (thigh, shin). tail_sit: angle of each piece, the first against the ground."""
    tail = tails(m)

    def walking(p):
        out = {'corpo': ((wave(p, 1.0, 0, 2), 0, wave(p, 1.3)), (0, wave(p, .35, .1, 2), 0)),
               'pescoco': ((wave(p, 2.2, .2, 2), 0, 0), None)}
        for i, b in enumerate(tail):
            out[b] = ((wave(p, 3, -.12 * i, 2), wave(p, tail_wag, -.12 * i), 0), None)
        return out

    def running(p):
        out = {'corpo': ((wave(p, 6, .05), 0, 0), (0, wave(p, 1.1, .3), 0)),
               'pescoco': ((-10 + wave(p, -7, .05), 0, 0), None),
               'mandibula': ((-9 + wave(p, 2, 0, 2), 0, 0), None),
               'orelha_e': ((16 + wave(p, 6, .2), 0, 0), None), 'orelha_d': ((16 + wave(p, 6, .2), 0, 0), None)}
        for i, b in enumerate(tail):
            out[b] = (((8 if i == 0 else 0) + wave(p, 9, -.14 * i - .1), 0, 0), None)
        return out

    legs.gait('andar', walk[0], walk[1], walk[2], .62, WALK, walking, crouch=.35)
    legs.gait('correr', run[0], run[1], run[2], .36, GALLOP, running, crouch=.7)

    def track(length, fn, n=16):
        bones = {}
        for i in range(n + 1):
            for b, (rot, pos) in fn(i / n).items():
                if rot:
                    bones.setdefault(b, {}).setdefault('rot', []).append((length * i / n, rot))
                if pos:
                    bones.setdefault(b, {}).setdefault('pos', []).append((length * i / n, pos))
        return bones

    def flick(p, at):
        return -14 * max(0.0, 1 - abs(p - at) / .035)

    def idle(p):
        out = {'corpo': (None, (0, wave(p, .18, 0, 2), 0)), 'pescoco': ((wave(p, 1.4, .1, 2), 0, 0), None),
               'orelha_e': ((flick(p, .3), 0, 0), None), 'orelha_d': ((flick(p, .72), 0, 0), None)}
        for i, b in enumerate(tail):
            out[b] = ((wave(p, 2, -.1 * i), wave(p, tail_wag, -.1 * i, 2), 0), None)
        if extra_idle:
            out.update(extra_idle(p))
        return out

    m.anims['parado'] = {'len': 4.0, 'loop': True, 'bones': track(4.0, idle, 32)}

    def sit_extra(lean):
        out = {'pescoco': ((-lean + head_sit, 0, 0), None)}
        for i, b in enumerate(tail):
            out[b] = ((tail_sit[i] - m.bones[b].rot[0] - (lean if i == 0 else 0), 0, 0), None)
        if extra_sit:
            out.update(extra_sit(lean))
        return out

    base = legs.sit('sentado', sit_extra, *sit)

    def sitting(p):
        out = {b: (r, q) for b, (r, q) in base.items()}
        r = out['pescoco'][0]
        out['pescoco'] = ((r[0] + wave(p, 1.3, 0, 2), 0, 0), None)
        for i, b in enumerate(tail):
            r = out[b][0]
            out[b] = ((r[0], wave(p, tail_wag * 1.6, -.1 * i, 2), 0), None)
        out['orelha_e'] = ((flick(p, .4), 0, 0), None)
        out['orelha_d'] = ((flick(p, .8), 0, 0), None)
        return out

    m.anims['sentado'] = {'len': 4.0, 'loop': True, 'bones': track(4.0, sitting, 32)}


def collar(m, c, s):
    """A band around the neck (dyed in game) and its tag."""
    m.bone('coleira', 'pescoco', c)
    m.centered('coleira', c, s, 'coleira')
    m.bone('medalha', 'pescoco', c)
    m.cube('medalha', (-.75, c[1] - 1.6, c[2] - s[2] / 2 - .6), (1.5, 1.5, .6), 'medalha')


def ring(m, bone, c, radius, axis, thick, width, part, n=16):
    """A hoop of n straight pieces around an axis ('x', 'y' or 'z')."""
    length = 2 * radius * math.tan(math.pi / n) + .15
    for i in range(n):
        a = 360 * i / n
        if axis == 'z':
            m.cube(bone, (c[0] - length / 2, c[1] + radius - thick / 2, c[2] - width / 2), (length, thick, width), part, (0, 0, a), c)
        elif axis == 'x':
            m.cube(bone, (c[0] - width / 2, c[1] + radius - thick / 2, c[2] - length / 2), (width, thick, length), part, (a, 0, 0), c)
        else:
            m.cube(bone, (c[0] - length / 2, c[1] - width / 2, c[2] - radius - thick / 2), (length, width, thick), part, (0, a, 0), c)


RED, GOLD, INK = rgb('#d42a1e'), rgb('#f0bf4c'), rgb('#2b2628')
WHITE, SHADE, STONE = rgb('#fbf8f1'), rgb('#cfcbc9'), rgb('#8f8c92')
FIRE = (rgb('#fff6c2'), rgb('#ffd34a'), rgb('#ff8f1f'), rgb('#e8401a'))

# Small drawings: w white, l light grey, g grey, r red, k ink, y gold, . nothing (or the fur under it).
INKS = {'w': WHITE, 'l': SHADE, 'g': STONE, 'r': RED, 'k': rgb('#1a1416'), 'y': rgb('#ffc53a')}
WING = """
..........ww....
.........wwg....
........wwg....w
.......wwwg...ww
......wwwg...wwg
.....wwwg...wwg.
....wwwwg..wwwg.
...wwwwg..wwwg..
..wwwwwwwwwwg..w
.wwwggggwwwg..ww
.wwgwwwwgwwwwwwg
wwgwwggwwgwwwwg.
wwgwgwwgwgwwwg..
wwgwgwgwwgwwg...
wwwgwwgwgwwwwww.
.wwwggggwwwwwwg.
.wwwwwwwwwwwwg..
..wwwwwwwwwgg...
...wwwwwwgg.....
.....gggg.......
""".split()
HOCK = """
......w.
.....wwg
...wwwg.
..wwwg.w
.wggwwwg
wgwwgwg.
wgwgwgw.
wwggwww.
.wwwwwg.
..gggg..
""".split()
# Half of the face, from the middle outwards.
FACE = """
r......
rr...r.
.r..rr.
.rr.r..
r.rrr..
rr.r..r
.r...rr
...kkkr
..kyykr
...kk.r
.....rr
...rrr.
.......
""".split()
# Side of the head, from the front to the back.
CHEEK = """
..............
r.............
rr............
.rr.....rrr...
..rrrrrrr.....
r...rrr.......
rrr...........
krrr....rrrr..
kkrrrrrrrr....
r...rrr.......
.r......rrr...
..rrrrrrr.....
..............
""".split()


def ink(drawing, u, v):
    """The letter of a drawing at u, v between 0 and 1."""
    row = drawing[min(len(drawing) - 1, max(0, int(v * len(drawing))))]
    return row[min(len(row) - 1, max(0, int(u * len(row))))]


def stroke(p, points, width):
    """True inside a brush stroke that thins out towards its end."""
    n = len(points) - 1
    for i in range(n):
        (ax, ay), (bx, by) = points[i], points[i + 1]
        dx, dy = bx - ax, by - ay
        t = max(0, min(1, ((p[0] - ax) * dx + (p[1] - ay) * dy) / (dx * dx + dy * dy)))
        if math.hypot(p[0] - ax - t * dx, p[1] - ay - t * dy) < width * (1.05 - .8 * (i + t) / n):
            return True
    return False


def spiral(c, r, turns, start, steps=18):
    """Points (z, y) of a spiral that closes in."""
    return [(c[0] + r * (1 - .8 * i / steps) * math.cos(math.radians(start) + 2 * math.pi * turns * i / steps),
             c[1] + r * (1 - .8 * i / steps) * math.sin(math.radians(start) + 2 * math.pi * turns * i / steps)) for i in range(steps + 1)]


MARKS = ((spiral((-6.8, 16.6), 3.3, 1.3, 110), .62), (((-1.6, 21), (1.5, 20.4), (4.2, 18.6), (5.6, 16.6)), .75),
         (((-1, 17.8), (1.6, 17.2), (4, 15.2)), .6), (((6.4, 21), (9.2, 20.2), (11.2, 18), (10.8, 15.8), (9, 15.4)), .75),
         (((-10.6, 21.5), (-8.6, 21.2), (-4.4, 21.8)), .6))

LEG_MARKS = ((((-9.6, 15.4), (-7.6, 15.6), (-5.6, 14.4), (-5, 12.8)), .75), (((-9.4, 13.2), (-7.8, 13.2), (-6.4, 12), (-6, 10.6)), .7),
             (((-9, 11), (-7.8, 10.8), (-6.8, 9.6)), .6), (((-8.6, 6.2), (-5, 6.2)), .5), (spiral((8.2, 14.6), 2.4, 1.2, 60), .6),
             (((6.2, 10.4), (8.4, 9.8), (9.6, 8.2)), .6))


def flame(m, bone, root, length, width, rot):
    """A tongue of fire: two crossed sheets that lick towards +z."""
    x, y, z = root
    m.cube(bone, (x - width / 2, y - .1, z), (width, .2, length), 'chama_deitada', rot, root)
    m.cube(bone, (x - .1, y - width / 2, z), (.2, width, length), 'chama_em_pe', rot, root)


def fire(u, v, seed):
    """Color of a flame at v from the root (0) to the tip (1), u across; None outside its ragged outline."""
    edge = (1 - v) ** .75 * (.98 - .35 * math.sin(math.pi * min(1, v * 3)) * (v < .33)) + .1 * math.sin(9 * v + seed)
    side = abs(u - .5 - .16 * math.sin(4.5 * v + seed)) * 2
    if side > edge:
        return None
    k = min(1, side / max(edge, .01) * .55 + v * .75)
    c = FIRE[0] if k < .28 else FIRE[1] if k < .5 else FIRE[2] if k < .78 else FIRE[3]
    return c, c


def okami():
    m = Model('okami')
    frame(m, (0, 17, -7), (0, 18.5, -8.5), -36, (0, 26, -8.5), (0, 19.5, 10.5), (-8, 24, 14, -14), (5, 5.4, 5.4, 5))
    legs = Legs(m, (7.5, 8.5), (8, 7, 5.4), (3, -7), (2.9, 8.5))
    legs.skin(((3.6, 4.6), (2.8, 3)), ((4.2, 6), (2.8, 3.4), (2.4, 2.6)), (3.4, 2, 4.8))
    m.cube('corpo', (-4.5, 11.5, -11.5), (9, 10.5, 10.5), 'tronco')
    m.cube('corpo', (-3.7, 13.4, -2), (7.4, 8, 9), 'tronco')
    m.cube('corpo', (-4.1, 13, 6), (8.2, 8.4, 5.8), 'tronco')
    # Mane: tufts with ragged ends, in three layers over the chest and two down the nape.
    m.cube('corpo', (-3.5, 9.4, -13), (7, 10.5, 3), 'tufo')
    m.cube('corpo', (-2.5, 7.8, -12.4), (5, 4.5, 3), 'tufo')
    m.cube('corpo', (-3, 9.6, -9.8), (6, 2.6, 7), 'pelo')
    m.cube('pescoco', (-3.4, 16.5, -12), (6.8, 10.5, 7), 'pelo')
    m.cube('pescoco', (-4, 16, -13), (8, 8, 3.4), 'tufo')
    m.cube('pescoco', (-3.3, 19.8, -13.3), (6.6, 5.6, 2), 'tufo')
    for y, z, l in ((22.5, -11.8, 6), (19, -11.4, 6), (21.5, -8.6, 6)):
        m.pair('pescoco', (3, y - l + 3, z), (1.3, l, 3.2), 'tufo', (0, 8, 14), (3.4, y + 3, z + 1.5))
    for y in (19, 22.6):
        m.cube('pescoco', (-2.2, y, -5.4), (4.4, 4.6, 1.4), 'tufo', (-24, 0, 0), (0, y + 4.6, -5))
    # Curled plumes over the shoulders and on the hocks.
    m.pair('corpo', (4.9, 17, -8), (.3, 12, 9.6), 'pluma', (-14, 14, -14), (4.9, 19, -6.4))
    for side, s in (('e', 1), ('d', -1)):
        x = s * 2.9 + (1.6 if s > 0 else -1.8)
        m.bone('pluma_' + side, 'pe_' + side, (x, 5, 8.6))
        m.cube('pluma_' + side, (x, 3.4, 8.6), (.2, 5.2, 4.2), 'pluma_pequena', (0, s * 18, 0), (x, 5, 8.6))
        x = s * 3 + (1.7 if s > 0 else -1.9)
        m.cube('antebraco_' + side, (x, 2.6, -6.6), (.2, 5.2, 4.2), 'pluma_pequena', (0, s * 18, 0), (x, 5, -6.6))
    # Head: narrow, with a long muzzle.
    m.cube('cabeca', (-3.5, 24.2, -15), (7, 6.5, 7), 'cabeca')
    m.cube('cabeca', (-1.8, 24.3, -20.4), (3.6, 3.2, 5.6), 'focinho')
    m.cube('cabeca', (-1, 26.5, -20.9), (2, 1.3, 1), 'nariz')
    m.cube('mandibula', (-1.4, 23.2, -19.4), (2.8, 1.3, 5.4), 'queixo')
    m.pair('cabeca', (2.8, 22.6, -13.4), (1.4, 6, 3.4), 'tufo', (0, 16, 16), (3.3, 28, -11.4))
    m.pair('cabeca', (2.8, 23, -10.6), (1.4, 6, 3.4), 'tufo', (0, 16, 24), (3.3, 28.4, -9))
    ears(m, (2.4, 30.2, -10.5), (-6, -12, -10))
    ear(m, (.8, 30, -11.4), (3.4, 2.6, 1.6), 'orelha')
    ear(m, (1.2, 32.6, -11.2), (2.4, 2, 1.3), 'orelha')
    ear(m, (1.7, 34.6, -11), (1.2, 1, 1), 'orelha')
    # Tail like a loaded brush.
    for i, (w, l) in enumerate(((3, 5.8), (5, 6.2), (6, 6), (4.2, 5))):
        m.cube('cauda%d' % (i + 1), (-w / 2, 19 - w / 2, 10 + 5.2 * i), (w, w, l), 'cauda')
    m.cube('cauda4', (-1.2, 17.8, 30), (2.4, 2.4, 3.4), 'cauda')
    # The sun disc floats over the back; its fire streams behind.
    c = (0, 31, 3)
    m.bone('disco', 'corpo', c, (24, 0, -10))
    m.bone('aro', 'disco', c)
    m.bone('chamas', 'disco', c)
    ring(m, 'aro', c, 6.4, 'y', 1.3, 1.5, 'aro', 16)
    ring(m, 'aro', c, 5.6, 'y', .6, .9, 'fio_de_ouro', 16)
    tongues = ((-100, 7, 4), (-74, 9, 4.6), (-48, 11.5, 5.4), (-22, 13.5, 6), (0, 15, 6.4), (22, 13.5, 6), (48, 11.5, 5.4), (74, 9, 4.6), (100, 7, 4), (128, 4.6, 3), (-128, 4.6, 3), (180, 3.4, 2.6), (154, 3.8, 2.6), (-154, 3.8, 2.6))
    for i, (a, length, width) in enumerate(tongues):
        r = math.radians(a)
        name = 'chama%d' % i
        root = (c[0] + 6.3 * math.sin(r), c[1], c[2] + 6.3 * math.cos(r))
        m.bone(name, 'chamas', root, (-8, a * .55 if abs(a) < 100 else a * .8, 0))
        flame(m, name, root, length, width, (0, 0, 0))
    chefe.add_sun(m, c)
    collar(m, (0, 21.4, -8.7), (8.8, 1.8, 10))

    def level(lean):
        return {'disco': ((-lean * .8, 0, 0), (0, 4.5, -3)), 'pluma_e': ((-88, 0, 0), None), 'pluma_d': ((-88, 0, 0), None)}

    moves(m, legs, (1.05, 10.5, 2.5), (.56, 21, 4.8), (70, -56), (34, -20, -16, -14), 6, 4,
          extra_idle=lambda p: {'disco': (None, (0, wave(p, .5), 0))}, extra_sit=level)
    # The disc has its own controller, so it never stops while the wolf changes gait.
    for name, seconds, turn, wild, n in (('disco', 4.0, 360, 1, 32), ('disco_dispara', 1.2, 720, 2, 24)):
        bones = {'aro': {'rot': [(seconds * i / 8, (0, turn * i / 8, 0)) for i in range(9)]}}
        for i in range(len(tongues)):
            j = bones['chama%d' % i] = {'rot': [], 'scale': []}
            for k in range(n + 1):
                p, t = k / n, seconds * k / n
                swell = 1 + (.7 * math.sin(math.pi * p) if wild == 2 else 0)
                j['rot'].append((t, (wave(p, 7, .13 * i, 4), wave(p, 9, .29 * i, 3), 0)))
                j['scale'].append((t, (1, 1, swell * (1 + wave(p, .16, .37 * i, 5)))))
        m.anims[name] = {'len': seconds, 'loop': name == 'disco', 'bones': bones}
    # Attack: rears its chest and throws the head up.
    hit = {'corpo': ((0, 0), (.15, 8), (.4, 11), (.75, 0)), 'pescoco': ((0, 0), (.15, 14), (.4, 18), (.75, 0)), 'mandibula': ((0, 0), (.18, -20), (.45, -16), (.75, 0))}
    m.anims['ataque'] = {'len': .75, 'loop': False, 'bones': {b: {'rot': [(t, (v, 0, 0)) for t, v in ks]} for b, ks in hit.items()}}
    chefe.fight(m, legs, len(tongues))

    def white(w, seed, dark=0.0):
        k = noise((w[0], w[1] * .45, w[2] * .7), 1.5, seed)
        return fur(mix(WHITE, SHADE, .75 * smooth(.45, .85, k) + dark), w, seed, .05)

    tufts = [q for b in m.bones.values() for q in b.cubes if q.part == 'tufo']

    def paint(part, p, w, n, f):
        if part == 'coleira':
            return shade((236, 236, 236), .92 + .1 * hash3(int(p[0] * 2 + 60), int(p[1] * 2), int(p[2] * 2 + 60), 5))
        if part == 'medalha':
            return shade(GOLD, .85 + .3 * hash3(int(p[0] * 2 + 60), int(p[1] * 2), 3, 6))
        if part in ('chama_deitada', 'chama_em_pe'):
            if f not in (('up', 'down') if part == 'chama_deitada' else ('west', 'east')):
                return None
            for bone in m.bones.values():
                for q in bone.cubes:
                    if q.part == part and all(q.o[i] - .01 <= p[i] <= q.o[i] + q.s[i] + .01 for i in range(3)):
                        i = 0 if part == 'chama_deitada' else 1
                        return fire((p[i] - q.o[i]) / q.s[i], (p[2] - q.o[2]) / q.s[2], len(bone.name) + q.s[2] * 2.3)
            return None
        if part == 'aro':
            c = mix(rgb('#6f8a66'), rgb('#b9c487'), noise(p, 1.5, 142))
            if f == 'up' and int(math.degrees(math.atan2(p[0], p[2] - 3)) / 11.25 + 40) % 2:
                c = shade(c, .72)
            return fur(c, p, 143, .1)
        if part == 'sol':
            c = mix(rgb('#fffbe0'), rgb('#ffc936'), noise((p[0] * 1.4, p[1] * 1.4, p[2] * 1.4), 1.3, 147))
            return c, c
        if part == 'fio_de_ouro':
            return fur(GOLD, p, 144, .15)
        if part == 'pluma':
            if f not in ('west', 'east'):
                return None
            k = ink(WING, (p[2] + 8) / 9.6, (29 - p[1]) / 12)
            return None if k == '.' else fur(INKS[k], p, 145, .05)
        if part == 'pluma_pequena':
            if f not in ('west', 'east'):
                return None
            k = ink(HOCK, (p[2] - (8.6 if p[2] > 0 else -6.6)) / 4.2, ((8.6 if p[2] > 0 else 7.8) - p[1]) / 5.2)
            return None if k == '.' else fur(INKS[k], p, 146, .05)
        if part == 'nariz':
            return INK
        if part == 'orelha':
            inner = f == 'north' and abs(abs(p[0]) - 2.4) < .85 and p[1] < 35.2
            return fur(RED, w, 149, .1) if inner else white(w, 149, .1 if p[1] > 34.6 else 0)
        if part in ('focinho', 'queixo'):
            if part == 'focinho' and f == 'up' and abs(p[0]) < .6 and p[2] < -16.8:
                return fur(RED, w, 150, .06)
            if part == 'focinho' and f in ('west', 'east') and p[1] < 24.8:
                return shade(INK, 1.5)
            return white(w, 150, .15 if part == 'queixo' else 0)
        if part == 'cabeca':
            v, k = (30.7 - p[1]) / 6.5, '.'
            if f == 'north':
                k = ink(FACE, abs(p[0]) / 3.5, v)
            elif f in ('west', 'east'):
                k = ink(CHEEK, (p[2] + 15) / 7, v)
            elif f == 'up' and p[2] < -11.5 and abs(p[0]) < .3 + .35 * (-11.5 - p[2]):
                k = 'r'
            if k == 'y':
                return INKS[k], INKS[k]
            return white(w, 151) if k == '.' else fur(INKS[k], w, 151, .06)
        if part == 'tufo':
            # Ragged lower end: locks of one to three texels of different lengths.
            for q in tufts:
                if all(q.o[i] - .01 <= p[i] <= q.o[i] + q.s[i] + .01 for i in range(3)):
                    side = p[2] if f in ('west', 'east') else p[0]
                    lock = hash3(int(math.floor(side * 2)) // 2, int(q.o[1] * 4), 7, 170)
                    if p[1] - q.o[1] < .4 + 1.6 * lock:
                        return None
                    break
            return None if f == 'down' else white(w, 153, .28 * smooth(13, 9, w[1]) + .1 * smooth(3, .8, p[1] - q.o[1]))
        if part == 'pelo':
            low = noise((w[0] * 1.6, 0, w[2] * 1.6), 1, 152)
            return white(w, 153, .28 * smooth(13, 9, w[1]) + .12 * low)
        if part == 'pata':
            return white(w, 154, .25 if w[1] < 1 else 0) if f != 'north' or w[1] > 1.2 or int(p[0] * 2 + 40) % 2 else INK
        if part == 'perna':
            if f in ('west', 'east') and any(stroke((w[2], w[1]), points, width) for points, width in LEG_MARKS):
                return fur(RED, w, 155, .06)
            return white(w, 156)
        if part == 'cauda':
            t = (p[2] - 10) / 21 + .22 * (noise((w[0] * 1.6, w[1] * 1.6, w[2] * .5), 1.2, 157) - .5)
            if t > .72:
                return fur(mix(INK, rgb('#5a3a34'), noise(w, 1.3, 158) * .6), w, 159, .15)
            return fur(mix(rgb('#8a6a60'), WHITE, smooth(.72, .5, t)), w, 160, .08) if t > .5 else white(w, 161)
        if f in ('west', 'east') and any(stroke((p[2], p[1]), points, width) for points, width in MARKS):
            return fur(RED, w, 162, .06)
        return white(w, 163, .3 * smooth(14.5, 11.5, w[1]))

    m.paint(paint)
    return m, {'center': (0, 19, 2), 'scale': 5.7}


# ---------------------------------------------------------------- what the disc gives

def espada():
    """A sword of the sun: pale blade with a red edge, gold guard, fire behind. The point looks at -z."""
    m = Model('espada')
    m.bone('raiz', None, (0, 0, 0))
    m.cube('raiz', (-1.5, -.25, -8), (3, .5, 10), 'fio')
    m.cube('raiz', (-1, -.25, -10), (2, .5, 2), 'fio')
    m.cube('raiz', (-.5, -.25, -11.5), (1, .5, 1.5), 'fio')
    m.centered('raiz', (0, 0, 2.4), (6, 1, 1), 'guarda')
    m.pair('raiz', (2.4, -.5, .6), (1, 1, 2), 'guarda', (0, -20, 0), (2.9, 0, 2.4))
    m.cube('raiz', (-.5, -.5, 2.8), (1, 1, 3.4), 'cabo')
    m.centered('raiz', (0, 0, 6.8), (1.6, .8, 1.6), 'guarda', (0, 45, 0))
    m.cube('raiz', (-1.8, -.1, 6.6), (3.6, .2, 7), 'chama_deitada')
    m.cube('raiz', (-.1, -1.8, 6.6), (.2, 3.6, 7), 'chama_em_pe')
    m.anims['voar'] = {'len': .8, 'loop': True, 'bones': {'raiz': {'rot': [(i * .1, (0, 0, 45 * i)) for i in range(9)]}}}

    def paint(part, p, w, n, f):
        if part.startswith('chama'):
            if f not in (('up', 'down') if part == 'chama_deitada' else ('west', 'east')):
                return None
            c = fire((p[0 if part == 'chama_deitada' else 1] + 1.8) / 3.6, (p[2] - 6.6) / 7, 1)
            return c and tuple(c[0]) + (225,)
        if part == 'fio':
            half = 1.5 if p[2] > -8 else 1 if p[2] > -10 else .5
            if abs(p[0]) > half - .5 and p[2] > -10:
                return rgb('#ff4a2a')
            return rgb('#ffffff') if abs(p[0]) < .5 else rgb('#ffe9ad')
        return rgb('#ffcf4d') if part == 'guarda' else rgb('#c4231c')

    m.paint(paint)
    return m, {'center': (0, 0, 0), 'scale': 12}


def escudo():
    """Two hoops, a crown of flames and a faint octagon of panes with the sun on them; the origin is the middle of the
    protected body."""
    m = Model('escudo', 1)
    m.bone('raiz')
    for name, rot in (('aro_a', (0, 0, 14)), ('aro_b', (0, 0, -30)), ('coroa', (0, 0, 0))):
        m.bone(name, 'raiz', (0, 0, 0), rot)
    ring(m, 'aro_a', (0, 0, 0), 21, 'y', 1, 2, 'ouro', 24)
    ring(m, 'aro_b', (0, 0, 0), 19.5, 'x', 1, 2, 'rubro', 24)
    for i in range(12):
        a = math.radians(30 * i)
        m.cube('coroa', (-3, -14, -20.1), (6, 9 if i % 2 else 7, .2), 'chama', (0, 30 * i, 0), (0, 0, 0))
    m.bone('vidro', 'raiz')
    side = 2 * 17 * math.tan(math.pi / 8)
    for i in range(8):
        m.cube('vidro', (-side / 2, -14, -17.25), (side, 28, .5), 'vidro', (0, 45 * i, 0), (0, 0, 0))
    spin = {'aro_a': (0, 360, 0), 'aro_b': (360, 0, 0), 'coroa': (0, -180, 0), 'vidro': (0, 90, 0)}
    m.anims['girar'] = {'len': 5.0, 'loop': True, 'bones': {
        b: {'rot': [(5.0 * i / 16, tuple(v * i / 16 for v in r)) for i in range(17)]} for b, r in spin.items()}}

    def paint(part, p, w, n, f):
        if part == 'vidro':
            if f not in ('north', 'south'):
                return None
            x, y = p[0], p[1]
            r, a = math.hypot(x, y), math.degrees(math.atan2(y, x)) % 45
            if abs(y) > 13:
                return (255, 207, 77, 150)
            if r < 3 or 4 < r < 5.2:
                return (226, 52, 30, 95)
            if 5.2 < r < 10 and abs(a - 22.5) < 7 - .55 * (r - 5):
                return (226, 52, 30, 80)
            return (255, 214, 120, 34)
        if part == 'chama':
            if f not in ('north', 'south'):
                return None
            c = fire((p[0] + 3) / 6, (p[1] + 14) / 9, 2)
            return c and tuple(c[0]) + (215,)
        return (rgb('#ffcf4d') if part == 'ouro' else rgb('#e2341e')) + (230,)

    m.paint(paint)
    return m, {'center': (0, 0, 0), 'scale': 6}


ALL = {'okami': okami}
LIGHTS = {'espada': espada, 'escudo': escudo}
