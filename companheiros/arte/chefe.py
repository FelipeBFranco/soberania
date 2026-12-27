"""What only the Okami of the temple does: rest, roar and fight. The clips go into the same model as the companion's.

The moment of each blow is in SunMove.java; CLIPS here and the ticks there have to agree."""
import math

from rig import wave

# seconds of each clip played once
CLIPS = {'rugido': 2.5, 'mira': 1.2, 'varrida': 2.0, 'onda': 1.9, 'uivo': 1.6, 'explosao': 3.6}


def lying(m, legs, head_up):
    """Belly on the ground, legs folded. head_up: awake and calm, or asleep with the chin on the paws."""
    drop = 10.2
    fr, hr = legs.front_rest, legs.hind_rest
    pose = {'corpo': ((0, 0, 0), (0, -drop, 0)), 'pescoco': ((-6 if head_up else -62, 0, 0), None),
            'cabeca': ((0, 0, 0) if head_up else (26, 0, 0), None),
            'disco': ((-24, 0, 10), (0, 1.5 if head_up else -3, 0)), 'pluma_e': ((-88, 0, 0), None), 'pluma_d': ((-88, 0, 0), None)}
    for side, s in (('e', 1), ('d', -1)):
        pose['braco_' + side] = ((-66 - fr[0], 0, 0), (s * .4, -drop, 0))
        pose['antebraco_' + side] = ((88 + 66 - (fr[1] - fr[0]), 0, 0), None)
        pose['coxa_' + side] = ((74 - hr[0], -s * 12, 0), (s * 1.2, -drop, 0))
        pose['canela_' + side] = ((-60 - 74 - (hr[1] - hr[0]), 0, 0), None)
        pose['pe_' + side] = ((88 + 60 - (hr[2] - hr[1]), 0, 0), None)
    for i, (turn, tilt) in enumerate(((22, 16), (26, 2), (30, -8), (30, -8))):
        # The tail curls around one side of the body, flat on the ground.
        pose['cauda%d' % (i + 1)] = ((tilt - m.bones['cauda%d' % (i + 1)].rot[0], turn, 0), None)
    return pose


def add_sun(m, c):
    """A ball of light in the middle of the disc; only shown in the last phase."""
    m.bone('sol', 'disco', c)
    for s in ((7, 7, 7), (9.4, 5, 5), (5, 9.4, 5), (5, 5, 9.4)):
        m.centered('sol', c, s, 'sol')


def shine(m):
    """The mask of the paint of the temple: what already shines, plus every red mark and the hoops of the disc."""
    out = [list(row) for row in m.glow]
    for y, row in enumerate(m.tex):
        for x, (r, g, b, a) in enumerate(row):
            if a and r > 130 and g < .42 * r and b < .42 * r:
                out[y][x] = r, g, b, 255
    for c in m.bones['aro'].cubes:
        for x, y, w, h in c.uv.values():
            for j in range(y, y + h):
                out[j][x:x + w] = m.tex[j][x:x + w]
    return out


def track(seconds, fn, n=16):
    bones = {}
    for i in range(n + 1):
        for b, (rot, pos, *size) in fn(i / n).items():
            for kind, v in (('rot', rot), ('pos', pos), ('scale', size[0] if size else None)):
                if v:
                    bones.setdefault(b, {}).setdefault(kind, []).append((seconds * i / n, v))
    return bones


def keys(m, name, bones):
    """bones: bone -> kind -> ((second, value), ...); a number stands for a turn around x or a size on every side."""
    out = {}
    for b, kinds in bones.items():
        for kind, ks in kinds.items():
            still = {'rot': lambda v: (v, 0, 0), 'pos': lambda v: (0, v, 0), 'scale': lambda v: (v, v, v)}[kind]
            out.setdefault(b, {})[kind] = [(t, v if isinstance(v, tuple) else still(v)) for t, v in ks]
    m.anims[name] = {'len': CLIPS[name], 'loop': False, 'bones': out}


def rear(legs, times, height, lean):
    """The front goes up and comes down hard: times are start, top, blow and end; the front legs follow the shoulders."""
    a, top, blow, end = times
    hip = legs.hind_hip[1]
    out = {}
    # The body turns about the shoulders, so it also has to rise and come back to keep the haunches in place.
    reach = hip + 7
    turn = math.radians(lean)
    lift, back = reach * math.sin(turn), reach * (1 - math.cos(turn))
    out['corpo'] = {'rot': ((a, 0), (top, lean), (blow - .08, lean), (blow, -4), (blow + .15, -2), (end, 0)),
                    'pos': ((a, 0), (top, (0, lift, back)), (blow - .08, (0, lift, back)), (blow, (0, -1.6, 0)), (blow + .15, (0, -1.2, 0)), (end, 0))}
    for side, s in (('e', 0), ('d', .06)):
        out['braco_' + side] = {'rot': ((a, 0), (top - s, 52), (blow - .08, 58), (blow, 6), (end, 0)),
                                'pos': ((a, 0), (top, (0, lift, back)), (blow - .08, (0, lift, back)), (blow, (0, -1.4, 0)), (end, 0))}
        out['antebraco_' + side] = {'rot': ((a, 0), (top - s, -78), (blow - .08, -60), (blow, 0), (end, 0))}
    return out


def fight(m, legs, flames):
    for name, up in (('dormindo', False), ('deitado', True)):
        base = lying(m, legs, up)

        def rest(p, base=base, up=up):
            out = dict(base)
            r = base['pescoco'][0]
            out['pescoco'] = ((r[0] + wave(p, 1.2 if up else 2, 0, 2 if up else 1), wave(p, 5, .2) if up else 0, 0), None)
            r = base['corpo'][1]
            out['corpo'] = ((wave(p, .5), 0, 0), (0, r[1] + wave(p, .25), 0))
            r = base['cauda4'][0]
            out['cauda4'] = ((r[0], r[1] + wave(p, 7, .1), 0), None)
            if up:
                blink = -16 * max(0.0, 1 - abs(p - .35) / .04)
                out['orelha_e'] = out['orelha_d'] = ((blink, 0, 0), None)
            return out

        m.anims[name] = {'len': 5.0, 'loop': True, 'bones': track(5.0, rest, 24)}

    crouch = {'corpo': {'rot': ((0, 0), (.35, -7), (1.1, -8), (1.2, 0)), 'pos': ((0, 0), (.35, -2.2), (1.1, (0, -2.4, 1.6)), (1.2, 0))}}
    keys(m, 'mira', {**crouch, 'pescoco': {'rot': ((0, 0), (.35, -26), (1.1, -30), (1.2, -8))},
                     'mandibula': {'rot': ((0, 0), (.4, -12), (1.2, -20))},
                     **{b: {'rot': ((0, 0), (.4, 14), (1.2, 6))} for b in ('cauda1', 'cauda2')},
                     **{'braco_' + s: {'rot': ((0, 0), (.35, 18), (.7, 18 if s == 'e' else -10), (.95, 18), (1.2, 0)), 'pos': ((0, 0), (.35, -1.8), (1.1, -1.8), (1.2, 0))} for s in 'ed'},
                     **{'antebraco_' + s: {'rot': ((0, 0), (.35, -24), (1.1, -24), (1.2, 0))} for s in 'ed'}})
    keys(m, 'rugido', {'corpo': {'rot': ((0, 0), (.5, -6), (.9, 6), (2.0, 6), (2.5, 0)), 'pos': ((0, 0), (.5, -1.6), (.9, .4), (2.0, .4), (2.5, 0))},
                       'pescoco': {'rot': ((0, 0), (.5, -30), (.9, 14), (1.2, 10), (1.5, 15), (1.8, 11), (2.0, 13), (2.5, 0))},
                       'mandibula': {'rot': ((0, 0), (.6, -4), (.9, -38), (1.9, -36), (2.3, 0))},
                       **{b: {'rot': ((0, 0), (.9, 14), (2.0, 14), (2.5, 0))} for b in ('cauda1', 'cauda2', 'cauda3')},
                       **{'orelha_' + s: {'rot': ((0, 0), (.9, 22), (2.0, 22), (2.5, 0))} for s in 'ed'}})
    keys(m, 'uivo', {'pescoco': {'rot': ((0, 0), (.35, -14), (.7, 30), (1.3, 32), (1.6, 0))}, 'corpo': {'rot': ((0, 0), (.7, 5), (1.3, 5), (1.6, 0))},
                     'mandibula': {'rot': ((0, 0), (.6, -26), (1.3, -24), (1.6, 0))}})
    keys(m, 'onda', {**rear(legs, (0, .75, 1.2, 1.9), 0, 34), 'mandibula': {'rot': ((0, 0), (.7, -20), (1.2, -34), (1.6, 0))},
                     'pescoco': {'rot': ((0, 0), (.75, -8), (1.12, -8), (1.2, -20), (1.9, 0))}})
    keys(m, 'varrida', {'corpo': {'rot': ((0, 0), (.6, -5), (1.2, -5), (1.35, 3), (2.0, 0)), 'pos': ((0, 0), (.6, -1.5), (1.2, -1.5), (1.35, 0), (2.0, 0))},
                        'pescoco': {'rot': ((0, 0), (.6, -24), (1.2, -26), (1.35, 6), (2.0, 0))}, 'mandibula': {'rot': ((0, 0), (1.2, -8), (1.35, -30), (1.8, 0))}})
    keys(m, 'explosao', {'corpo': {'rot': ((0, 0), (.6, 6), (3.0, 8), (3.2, -6), (3.6, 0))}, 'pescoco': {'rot': ((0, 0), (.6, 24), (3.0, 30), (3.2, -18), (3.6, 0))},
                         'mandibula': {'rot': ((0, 0), (.8, -14), (3.0, -20), (3.2, -36), (3.6, 0))}})

    # The disc moves on its own controller; these replace its slow turn for a while.
    def disc(name, seconds, path, turns, wild, loop=False, n=24):
        """path: (second, height, size, lying down from 0 to 1)."""
        d = {'rot': [(t, (-24 * flat, 0, 10 * flat)) for t, _, _, flat in path], 'pos': [(t, (0, h, 0)) for t, h, _, _ in path],
             'scale': [(t, (k, k, k)) for t, _, k, _ in path]}
        bones = {'disco': d}
        for b in ('aro', 'chamas') if turns else ():
            bones[b] = {'rot': [(seconds * i / n, (0, 360 * turns * (i / n) ** (1 if loop else 1.6), 0)) for i in range(n + 1)]}
        for i in range(flames):
            j = bones['chama%d' % i] = {'rot': [], 'scale': []}
            for k in range(n + 1):
                p = k / n
                j['rot'].append((seconds * p, (wave(p, 6, .13 * i, 4), wave(p, 8, .29 * i, 3), 0)))
                j['scale'].append((seconds * p, (1, 1, wild * (1 + wave(p, .18, .37 * i, 5)))))
        m.anims[name] = {'len': seconds, 'loop': loop, 'bones': bones}

    disc('disco_varrida', 2.0, ((0, 0, 1, 0), (.7, 2, 1.25, 1), (1.15, -14, 1.5, 1), (1.3, -17, 2.7, 1), (1.6, -17, 2.7, 1), (2.0, 0, 1, 0)), 3, 1.15)
    disc('disco_sol', 3.0, ((0, 5, 1.55, .6), (1.5, 6, 1.6, .6), (3.0, 5, 1.55, .6)), 2, 1.25, True)
    disc('disco_explosao', 3.6, ((0, 5, 1.55, .6), (1.2, 16, 1.9, 1), (3.0, 18, 2.5, 1), (3.2, 18, 3.6, 1), (3.6, 5, 1.55, .6)), 5, 1.3)
    m.anims['atordoado'] = {'len': 2.0, 'loop': True, 'bones': track(2.0, lambda p: {
        'corpo': ((-5 + wave(p, 2), 0, wave(p, 4)), (wave(p, .5), -1.4, 0)), 'pescoco': ((-34 + wave(p, 5, .1, 2), wave(p, 12, .2), 0), None),
        'mandibula': ((-14, 0, 0), None), 'orelha_e': ((-24, 0, 0), None), 'orelha_d': ((-24, 0, 0), None),
        'braco_e': ((7, 0, -4), (0, -1.4, 0)), 'braco_d': ((-5, 0, 4), (0, -1.4, 0)), 'antebraco_e': ((-12, 0, 0), None), 'antebraco_d': ((-8, 0, 0), None)})}
