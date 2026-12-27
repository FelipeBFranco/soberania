"""The six pets adapted from the Cobblemon models kept in arte/cobblemon (see CREDITOS.md for authors, license and changes).

Shapes, colors and, where there were any, standing and walking poses are theirs. The missing gaits, the sitting pose, the ears and
tails that move by themselves, the collar and the saddle are ours."""
import math
import os
import re

from bedrock import Clips, load_geo
from nucleo import Bone, Cube, add, apply, hash3, mix, mul, read_png, rgb, shade, sub
from rig import GALLOP, WALK, Rig, clip, drop, lowest, put, transpose, wave, wrap

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'cobblemon')
UNUSED = r'^locator|happy|_sad|angry|hurt|recoil|shocked|ditto|mouth_open|jaw_open'


class Pet:
    def __init__(self, name, source, head, idle_seconds, unused=UNUSED):
        self.m = m = load_geo(os.path.join(HERE, source + '.geo.json'), name)
        self.clips = Clips(os.path.join(HERE, source + '.animation.json'))
        m.tex = read_png(os.path.join(HERE, source + '.png'))
        glow = os.path.join(HERE, source + '_emissive.png')
        m.glow = read_png(glow) if os.path.exists(glow) else None
        m.has_glow = m.glow is not None
        drop(m, lambda b: re.search(unused, b))
        wrap(m, head, 'cabeca')
        for b in m.bones.values():
            for c in b.cubes:
                # Both sides of a sheet are drawn; a hair of thickness keeps them from fighting for the same place.
                if min(c.s) == 0:
                    c.inflate = max(c.inflate, .02)
                c.uv = {f: r for f, r in c.uv.items() if r[2] and r[3]}
        self.idle_seconds = idle_seconds
        blink = self.clips.pose('blink', .05)
        self.lids = {b: v for b, v in blink.items() if b in m.bones}
        self.base = self.still(0)
        self.gear = []

    def still(self, t, name='ground_idle'):
        return {b: v for b, v in self.clips.pose(name, t).items() if b in self.m.bones and b not in self.lids}

    # ---- gear

    def attach(self, name, parent):
        """A bone on the parent whose cubes are given where they stand in the resting pose. Returns the shift to apply to them."""
        m = self.m
        t = m.transforms(self.base)[parent]
        p = m.bones[parent].pivot
        r = transpose(t[0])
        ry = math.asin(max(-1, min(1, -r[2][0])))
        rot = tuple(math.degrees(v) for v in (math.atan2(r[2][1], r[2][2]), ry, math.atan2(r[1][0], r[0][0])))
        m.bones[name] = Bone(name, parent, p, rot)
        return sub(p, apply(t, p))

    def wear(self, bone, shift, o, s, part, rot=(0, 0, 0), pivot=None):
        c = Cube(add(o, shift), s, part, rot, add(pivot, shift) if pivot else None)
        c.shift = shift
        self.m.bones[bone].cubes.append(c)
        self.gear.append(c)

    def collar(self, parent, o, s, rot=(0, 0, 0), tag=None):
        """A band around the neck, dyed in game, and its tag."""
        shift = self.attach('coleira', parent)
        pivot = tuple(o[i] + s[i] / 2 for i in range(3))
        self.wear('coleira', shift, o, s, 'coleira', rot, pivot)
        self.attach('medalha', parent)
        x, y, z = tag or (0, o[1] - .8, o[2] - .4)
        self.wear('medalha', shift, (x - 1, y - 1, z - .5), (2, 2, 1), 'medalha', rot, pivot)

    def saddle(self, parent, top, w, z, length, cloth, trim, side=6, tilt=0):
        """Blanket, seat with pommel and cantle, girth and stirrups. top is the height of the back, w its width."""
        shift = self.attach('sela', parent)
        mid = (0, top, z + length / 2)

        def piece(o, s, part):
            self.wear('sela', shift, o, s, part, (tilt, 0, 0), mid)

        self.cloth, self.trim = rgb(cloth), rgb(trim)
        h = w / 2
        piece((-h - .5, top - .5, z - 1), (w + 1, 1, length + 2), 'manta')
        for x in (-h - 1, h):
            piece((x, top - side, z - 1), (1, side + .3, length + 2), 'manta')
        piece((-h - .75, top - side - 3, z + length / 2 - 1), (w + 1.5, side + 2, 2), 'cinta')
        piece((-h + 1, top + .5, z), (w - 2, 1, length), 'couro')
        piece((-h + 1.5, top + 1, z + length - 1), (w - 3, 2, 1), 'couro')
        piece((-1, top + 1, z), (2, 2, 1), 'couro')
        piece((-1, top + 3, z - .25), (2, 1, 1.5), 'metal')
        for x in (-h - 1.6, h + .6):
            piece((x, top - side - 1, z + 1.5), (1, side + 1, 1), 'couro')
            piece((x - .5, top - side - 2, z + 1), (2, 1, 2), 'metal')
        self.seat = (top + 1.5, z + length / 2 + .3)

    def dress(self):
        """Paints our own pieces on a strip added below the original texture, which stays as it was."""
        m = self.m
        rects = sorted(((max(1, math.ceil(h - .01)), max(1, math.ceil(w - .01)), i, f) for i, c in enumerate(self.gear)
                        for f in ('north', 'south', 'east', 'west', 'up', 'down') for w, h in (c.face_size(f),)), key=lambda r: (-r[0], -r[1]))
        x = row = 0
        y = m.height
        for h, w, i, f in rects:
            if x + w > m.width:
                x, y, row = 0, y + row, 0
            self.gear[i].uv[f] = (x, y, w, h)
            x, row = x + w, max(row, h)
        height = m.height
        while height < y + row:
            height += 32
        blank = [(0, 0, 0, 0)] * m.width
        m.tex = [r[:] for r in m.tex] + [blank[:] for _ in range(height - m.height)]
        if m.glow:
            m.glow = [r[:] for r in m.glow] + [blank[:] for _ in range(height - m.height)]
        m.height = height
        for i, c in enumerate(self.gear):
            for f, (x, y, w, h) in c.uv.items():
                for b in range(h):
                    for a in range(w):
                        m.tex[y + b][x + a] = tuple(round(max(0, min(255, v))) for v in self.paint(c.part, f, a, b, w, h, i)) + (255,)

    def paint(self, part, f, a, b, w, h, seed):
        k = hash3(a + 9 * seed, b, len(f), 5) - .5
        edge = min(a, w - 1 - a, b, h - 1 - b)
        if part == 'coleira':
            return shade((236, 236, 236), 1 + .1 * k)
        if part in ('medalha', 'metal'):
            return shade(mix(rgb('#f2cf6b'), rgb('#b97f2c'), (a + b) / max(1, w + h - 2)), 1 + .1 * k)
        if part == 'couro':
            return shade(rgb('#8a5230') if edge else rgb('#6b3d22'), 1 + .12 * k)
        if part == 'cinta':
            return shade(rgb('#5b341e'), 1 + .12 * k)
        border = b == h - 1 or a in (0, w - 1) if f in ('east', 'west') else f in ('up',) and b in (0, h - 1)
        if border:
            return shade(self.trim, 1 + .08 * k)
        return shade(self.cloth, 1 + .1 * k)

    # ---- animations

    def act(self, name, frames):
        """A move that is played once over the gait: only the bones it really turns get a track, so that the legs go on walking."""
        still = frames[0][1]
        near = lambda a, b: all(abs(x - y) < 1e-3 for u, v in zip(a, b) for x, y in zip(u, v))
        rest = ((0, 0, 0), (0, 0, 0))
        moved = {b for _, p in frames for b in p if not near(p[b][:2], still.get(b, rest)[:2])}
        self.acts = getattr(self, 'acts', {})
        self.acts[name] = frames, sorted(moved, key=list(self.m.bones).index)

    def add_clip(self, name, frames, loop=True):
        self.frames = getattr(self, 'frames', {})
        self.frames[name] = (frames, loop)

    def finish(self, blinks=(2.9,), cycle=4.6):
        m = self.m
        self.dress()
        bones = sorted({b for frames, _ in self.frames.values() for _, p in frames for b in p}, key=list(m.bones).index)
        for name, (frames, loop) in self.frames.items():
            m.anims[name] = clip(frames, bones, loop)
        for name, (frames, moved) in self.acts.items():
            m.anims[name] = clip(frames, moved, False)
        face = {}
        for b, (_, shut, _) in self.lids.items():
            keys = [(0, (0, 0, 0))]
            for t in blinks:
                keys += [(t, (0, 0, 0)), (t + .01, shut), (t + .14, shut), (t + .15, (0, 0, 0))]
            face[b] = {'pos': keys + [(cycle, (0, 0, 0))]}
        m.anims['rosto'] = {'len': cycle, 'loop': True, 'bones': face}
        return m

    def own(self, name, seconds, samples, extra=None):
        """Frames of one of the original animations; a loop that does not close is eased into its beginning."""
        frames = []
        first, last = self.still(0, name), self.still(seconds - 1e-6, name)
        for i in range(samples + 1):
            t = seconds * i / samples
            pose = self.still(min(t, seconds - 1e-6), name)
            f = max(0.0, (i / samples - .6) / .4)
            f = f * f * (3 - 2 * f)
            for b in pose:
                pose[b] = tuple(tuple(v + (x - y) * f for v, x, y in zip(*c)) for c in zip(pose[b], first[b], last[b]))
            if extra:
                extra(i / samples, pose)
            frames.append((t, pose))
        return frames

    def stroll(self, name, legs, seconds, samples=48):
        """Speed over the ground of an original gait, from the paws that are down."""
        frames = self.own(name, seconds, samples)
        speeds = []
        spots = [[apply(self.m.transforms(p)[leg[-1]], self.m.bones[leg[-1]].pivot) for leg in legs] for _, p in frames]
        for k in range(len(legs)):
            floor = min(s[k][1] for s in spots)
            speeds += [(b[k][2] - a[k][2]) / (seconds / samples) / 16 for a, b in zip(spots, spots[1:]) if max(a[k][1], b[k][1]) < floor + .9 and b[k][2] > a[k][2]]
        speeds.sort()
        return speeds[len(speeds) // 2]


def flick(p, at, amp):
    """A short twitch of an ear."""
    return amp * max(0.0, 1 - abs(p - at) / .02)


class Shape:
    """Which bones play which part."""

    def __init__(self, root, waist, chest, neck, tails, ears, legs, twins=(), follow=None, hair=()):
        self.root, self.waist, self.chest, self.neck, self.tails, self.ears = root, waist, chest, neck, tails, ears
        self.legs, self.twins, self.follow, self.hair = legs, twins, follow, hair


def swing(pose, tails, p, yaw, pitch=0, times=1, delay=.09, lift=None):
    for k, chain in enumerate(tails):
        for i, b in enumerate(chain):
            put(pose, b, ((lift[i] if lift and i < len(lift) else 0) + wave(p, pitch, -delay * i - .03 * k, times),
                          wave(p, yaw, -delay * i - .03 * k, times), 0))


def idle(pet, s, rig, wag=4, breath=.2):
    """The original standing pose with breath, ears and tail; the paws stay put."""
    n = 64
    frames = []
    for i in range(n + 1):
        p = i / n
        pose = pet.still(pet.idle_seconds * p % pet.idle_seconds)
        put(pose, s.root, pos=(0, wave(p, breath * .6, 0, 2) - breath * .6, 0))
        put(pose, s.chest, (wave(p, .7, 0, 2), 0, 0))
        put(pose, s.neck, (wave(p, 1.3, .12, 2), 0, 0))
        swing(pose, s.tails, p, wag, wag * .3, 2)
        put(pose, s.ears[0], (flick(p, .22, -13) + flick(p, .27, -9), 0, 0))
        put(pose, s.ears[1], (flick(p, .7, -13), 0, 0))
        frames.append((pet.idle_seconds * p, rig.stand(pose)))
    return frames


def walking(s, crouch, wag=7, nod=2.2, roll=1.4, bob=.35, lift=None, sway=2.2):
    def body(p, pose):
        put(pose, s.root, (wave(p, .8, 0, 2), 0, wave(p, roll, .1)), (0, wave(p, bob, .1, 2) - crouch, 0))
        put(pose, s.waist, (0, wave(p, sway, .2), 0))
        put(pose, s.chest, (0, wave(p, -1.8 * sway, .2), 0))
        put(pose, s.neck, (wave(p, nod, .25, 2), wave(p, .8 * sway, .2), 0))
        swing(pose, s.tails, p, wag, 2, 1, lift=lift)
        for b in s.hair:
            put(pose, b, (wave(p, 3, -.1, 2), 0, 0))
    return body


def running(s, crouch, flex=9, bob=1.3, neck=-12, tail=8, ears=18, lift=None, pitch=4):
    def body(p, pose):
        # Gathered when the hind feet land (0), stretched when the front ones do (.5).
        put(pose, s.root, (wave(p, pitch, .02), 0, 0), (0, wave(p, bob, -.42, 1) - crouch, wave(p, .6, .25)))
        bend = wave(p, flex, .3)
        put(pose, s.waist, (bend * .55, 0, 0))
        put(pose, s.chest, (-bend, 0, 0))
        put(pose, s.neck, (neck + bend * .5 - wave(p, pitch, .02), 0, 0))
        swing(pose, s.tails, p, 0, tail, 1, .13, lift)
        for b in s.ears:
            put(pose, b, (ears + wave(p, 7, .15), 0, 0))
        for b in s.hair:
            put(pose, b, (6 + wave(p, 8, -.1), 0, 0))
    return body


def sitting(pet, s, rig, drop_by, fold, reach=0.0, front=0.0, neck=0.0, tails=None, lean=None, chest=0.0, spread=0, wag=6, extra=None, level=True):
    """The haunches come down, the front legs stay straight. fold: angles of the joints of a hind leg; reach and front move the
    hind and the front paws forward."""
    m = pet.m
    hip, shoulder = m.bones[s.waist].pivot, m.bones[s.legs[0][0]].pivot
    length = hip[2] - shoulder[2]
    lean = math.degrees(math.asin(min(.8, (drop_by - .8) / length))) if lean is None else lean
    still = dict(pet.base)
    put(still, s.root, pos=(0, -drop_by, 0))
    put(still, s.waist, (lean, 0, 0))
    put(still, s.chest, (chest, 0, 0))
    put(still, s.neck, (neck - lean - chest, 0, 0))
    for chain in s.tails:
        for i, b in enumerate(chain):
            put(still, b, ((tails[i] if i < len(tails) else 0) - (lean if not i and level else 0), 0, 0))
    if extra:
        extra(still)
    n, seconds = 48, 4.0
    frames = []
    shoulder_z = None
    for i in range(n + 1):
        p = i / n
        pose = dict(still)
        put(pose, s.chest, (wave(p, .8, 0, 2), 0, 0))
        put(pose, s.neck, (wave(p, 1.2, .1, 2), 0, 0))
        put(pose, s.ears[0], (flick(p, .35, -13), 0, 0))
        put(pose, s.ears[1], (flick(p, .8, -13) + flick(p, .84, -9), 0, 0))
        for k, chain in enumerate(s.tails):
            for j, b in enumerate(chain):
                put(pose, b, (0, wave(p, wag, -.1 * j, 2), 0))
        rig.settle(pose)
        world = m.transforms(pose)
        if shoulder_z is None:
            shoulder_z = apply(world[s.legs[0][0]], m.bones[s.legs[0][0]].pivot)[2]
            hip_z = apply(world[s.legs[2][0]], m.bones[s.legs[2][0]].pivot)[2]
        for k, (spot, tilt) in enumerate(rig.feet):
            chain = s.legs[k]
            if k < 2:
                rig.reach(pose, k, (spot[1], shoulder_z - front), 0, (-lean,) + (0,) * (len(chain) - 1))
            else:
                put(pose, chain[0], (0, (1 if m.bones[chain[0]].pivot[0] < 0 else -1) * -spread, 0))
                rig.reach(pose, k, (spot[1], hip_z - reach), 0, fold, .01)
        frames.append((seconds * p, pose))
    return frames


def curve(p, *keys):
    """Smooth passage through (moment, value) pairs."""
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if p <= t1:
            f = max(0.0, (p - t0) / (t1 - t0))
            return a + (b - a) * f * f * (3 - 2 * f)
    return keys[-1][1]


def biting(pet, s, seconds=.55, jaw=None, reach=2.2):
    """Draws the neck back and snaps forward."""
    frames = []
    for i in range(17):
        p, pose = i / 16, dict(pet.base)
        back = curve(p, (0, 0), (.3, 1), (.5, -1), (.7, -.7), (1, 0))
        put(pose, s.chest, (5 * back, 0, 0))
        put(pose, s.neck, (16 * back, 0, 0), (0, 0, reach * back))
        for b in s.ears:
            put(pose, b, (curve(p, (0, 0), (.35, 22), (.8, 16), (1, 0)), 0, 0))
        if jaw:
            put(pose, jaw, (curve(p, (0, 0), (.3, -26), (.48, -24), (.56, 0), (1, 0)), 0, 0))
        frames.append((seconds * p, pose))
    pet.act('ataque', frames)


def howling(pet, s, seconds=1.5, jaw=None, up=26, down=-14, tail=18):
    """Its own blow: gathers with the head low, throws it up and comes down on the foe. By half a second it is out."""
    frames = []
    for i in range(37):
        p, pose = i / 36, dict(pet.base)
        head = curve(p, (0, 0), (.16, down), (.34, up), (.62, up * .8), (.82, down * .4), (1, 0))
        shake = wave(p, 1.6, 0, 9) * curve(p, (0, 0), (.3, 1), (.62, 1), (.75, 0), (1, 0))
        put(pose, s.chest, (head * .3, 0, 0))
        put(pose, s.neck, (head * .75, shake, 0))
        for b in s.ears:
            put(pose, b, (curve(p, (0, 0), (.2, 24), (.65, 18), (1, 0)), 0, 0))
        for chain in s.tails:
            for k, b in enumerate(chain[:3]):
                put(pose, b, (-curve(p, (0, 0), (.3, tail), (.65, tail * .8), (1, 0)) / (k + 1), 0, 0))
        if jaw:
            put(pose, jaw, (curve(p, (0, 0), (.16, 0), (.32, -30), (.64, -26), (.78, 0), (1, 0)), 0, 0))
        frames.append((seconds * p, pose))
    pet.act('especial', frames)


def crying(pet, name='cry', start=0.0, end=2.5, seconds=1.5):
    """Its own blow with the cry the original has, a little faster."""
    frames, pose0 = [], pet.still(0, name)
    for i in range(41):
        p = i / 40
        pose = dict(pet.base)
        edge = curve(p, (0, 0), (.08, 1), (.88, 1), (1, 0))
        for b, now in pet.still(start + (end - start) * p, name).items():
            put(pose, b, tuple(v * edge for v in now[0]), tuple(v * edge for v in now[1]))
        frames.append((seconds * p, pose))
    pet.act('especial', frames)


def fainted(pet, s, rig, drop_by, front, hind, folds, neck=-24, tails=(-14,), head=0):
    """Lying on its belly, the paws ahead, the chin near the ground. Breathes slowly."""
    m = pet.m
    still = dict(pet.base)
    put(still, s.root, pos=(0, -drop_by, 0))
    put(still, s.neck, (neck, 0, 0))
    put(still, 'cabeca', (head, 0, 0))
    for b in s.ears:
        put(still, b, (28, 0, 0))
    for chain in s.tails:
        for i, b in enumerate(chain):
            put(still, b, ((tails[i] if i < len(tails) else 0), 0, 0))
    frames = []
    for i in range(25):
        p, pose = i / 24, dict(still)
        put(pose, s.chest, (wave(p, .9), 0, 0))
        put(pose, s.neck, (wave(p, -.9), 0, 0))
        rig.settle(pose)
        for k, ((x, y, z), tilt) in enumerate(rig.feet):
            rig.reach(pose, k, (y, z - (front if k < 2 else hind)), 0, folds[k // 2], .01)
        frames.append((4.0 * p, pose))
    pet.add_clip('desmaiado', frames)


# ---------------------------------------------------------------- the six

def lanes(pattern, *pieces):
    """front/back x left/right chains out of name patterns such as 'leg_{fb}_{lr}2'."""
    return [[p.format(lr=side, **pattern[end]) for p in pieces[end]] for end in (0, 1) for side in ('left', 'right')]


def report(pet, rig, s):
    pet.m.legs_error = rig.slips + [round(rig.worst, 2)]
    return pet


def lycanroc():
    """Lycanroc, midday form: the mountain dog with stone spikes in its mane."""
    pet = Pet('lycanroc', 'lycanroc_midday', 'head_angle', 4.0)
    s = Shape('body', 'hips', 'torso3', 'neck', [['tail', 'tail2', 'tail3', 'tail4', 'tail5']], ('ear_left', 'ear_right'),
              [['leg_front_%s' % k, 'leg_front_%s2' % k, 'foot_front_%s' % k] for k in ('left', 'right')]
              + [['leg_back_%s' % k, 'leg_back_%s2' % k, 'foot_back_%s' % k] for k in ('left', 'right')],
              twins=(('torso2', 'ftorso2'), ('torso3', 'ftorso3')), hair=('neck_fluff_top_middle', 'neck_fluff_back_middle'))
    pet.collar('neck', (-4.9, 12.4, -13), (9.8, 7, 2), (-20, 0, 0), (0, 12.2, -13.4))
    pet.saddle('torso2', 18.4, 8, -2.6, 8, '#3d5a45', '#d9c48a', 5)
    rig = Rig(pet.m, pet.base, s.legs, s.twins, s.follow)
    m = pet.m
    pet.add_clip('parado', idle(pet, s, rig, 5))
    f, m.gait_speed['andar'] = rig.gait(1.0, 11, 2.6, .62, WALK, walking(s, .6), ((25, -45), (20, -40)), length=5)
    pet.add_clip('andar', f)
    f, m.gait_speed['correr'] = rig.gait(.52, 15.5, 5, .36, GALLOP, running(s, .9, bob=.8, lift=(-22, 6, 6)), ((40, -75), (35, -60)), length=5)
    pet.add_clip('correr', f)
    pet.add_clip('sentado', sitting(pet, s, rig, 8.2, (75, -100), 4.5, .5, 4, (24, -12, -26, -12, -8), spread=12))
    biting(pet, s)
    howling(pet, s)
    fainted(pet, s, rig, 8.5, 5, 4, ((60, -110), (70, -120)))
    return report(pet, rig, s), 1.2


def arcanine():
    """Arcanine: the big striped dog with a cream mane. Its walk and its run are the original ones."""
    pet = Pet('arcanine', 'arcanine', 'head', 8.0)
    s = Shape('body', 'waist', 'upper_torso', 'neck', [['tail', 'tail2', 'tail3', 'tail4']], ('ear_left', 'ear_right'),
              [['leg_front_%s' % k, 'leg_front_%s2' % k, 'foot_front_%s' % k] for k in ('left', 'right')]
              + [['leg_back_%s' % k, 'leg_back_%s2' % k, 'leg_back_%s3' % k, 'foot_back_%s' % k] for k in ('left', 'right')])
    m = pet.m
    if m.bones['leg_front_left'].parent != 'upper_torso':
        s.follow = {'leg_front_left': 'upper_torso', 'leg_front_right': 'upper_torso'}
    pet.collar('neck', (-5.8, 21.7, -17.6), (11.6, 2, 12.6), (4, 0, 0), (0, 21.6, -18))
    pet.saddle('upper_torso', 22, 13, -4.5, 8, '#23456b', '#e3c878', 7)
    rig = Rig(m, pet.base, s.legs, s.twins, s.follow)

    def dry(_, pose):
        """The long hair of the hind legs is lifted whenever it would sink into the ground."""
        for k in ('left', 'right'):
            for _ in range(12):
                if lowest(m, pose, 'leg_fluff_back_' + k)[0] > -.4:
                    break
                put(pose, 'leg_fluff_back_' + k, (-7, 0, 0))

    pet.add_clip('parado', pet.own('ground_idle', 8.0, 64, dry))
    pet.add_clip('andar', pet.own('ground_walk', 1.3333, 24, dry))
    pet.add_clip('correr', pet.own('ground_run', .5, 20, dry))
    m.gait_speed = {'andar': pet.stroll('ground_walk', s.legs, 1.3333), 'correr': pet.stroll('ground_run', s.legs, .5)}
    frames = sitting(pet, s, rig, 8.5, (70, -90, 80), 5, 1, 4, (-4, -6), spread=14)
    for _, pose in frames:
        dry(0, pose)
    pet.add_clip('sentado', frames)
    biting(pet, s, jaw='jaw')
    howling(pet, s, jaw='jaw', up=20, down=-10, tail=10)
    fainted(pet, s, rig, 10, 6, 5, ((60, -110), (70, -110, 60)))
    return report(pet, rig, s), 1.05


def ninetales():
    """Ninetales: the slender cream dog whose nine tails open like a fan."""
    pet = Pet('ninetales', 'ninetales', 'head_rotation', 4.0)
    m = pet.m
    tails = [[b for b in m.bones if re.fullmatch('tail_%s(_?[0-9]|_rotation)' % k, b)] for k in
             ('middle', 'left1', 'right1', 'left2', 'right2', 'left3', 'right3', 'left4', 'right4')]
    tails[0] = ['tail_middle'] + [b for b in tails[0] if b != 'tail_middle']
    s = Shape('body', 'torso', 'chest', 'neck', [t[:5] for t in tails], ('ear_left', 'ear_right'),
              [['leg_front_%s' % k, 'leg_front_%s2' % k, 'leg_front_%s3' % k, 'foot_front_%s' % k] for k in ('left', 'right')]
              + [['leg_back_%s' % k, 'leg_back_%s2' % k, 'leg_back_%s3' % k, 'foot_back_%s' % k] for k in ('left', 'right')],
              follow={'leg_front_left': 'chest', 'leg_front_right': 'chest', 'tails': 'torso'}, hair=('hair_back_top', 'hair_back_bottom'))
    pet.collar('neck', (-3.6, 17.2, -11.8), (7.2, 2, 8), (-12, 0, 0), (0, 17, -12.2))
    pet.saddle('torso', 18.5, 7, -2.4, 8, '#7a2f4a', '#e8d9a8', 5, 4)
    rig = Rig(m, pet.base, s.legs, s.twins, s.follow)
    pet.add_clip('parado', idle(pet, s, rig, 1.5))
    f, m.gait_speed['andar'] = rig.gait(1.0, 10.5, 2.6, .62, WALK, walking(s, .5, 1.5), ((25, -35, -15), (20, -30, 25)))
    pet.add_clip('andar', f)
    f, m.gait_speed['correr'] = rig.gait(.5, 13.5, 5, .36, GALLOP, running(s, 1.1, 8, .8, tail=2.5, lift=(3,)), ((40, -60, -30), (35, -45, 40)))
    pet.add_clip('correr', f)

    def up(pose):
        put(pose, 'tails', (-34, 0, 0))
    pet.add_clip('sentado', sitting(pet, s, rig, 8.6, (70, -85, 80), 5, .5, 4, (), spread=12, wag=1.5, extra=up, level=False))
    biting(pet, s, jaw='jaw')
    crying(pet, end=2.0)
    fainted(pet, s, rig, 9, 5, 4, ((50, -90, -20), (70, -110, 60)))
    return report(pet, rig, s), 1.2


def small(name, source, spine):
    legs = ([['front_leg_%s' % k, 'elbow_%s' % k, 'frontpaw_%s' % k] for k in ('left', 'right')]
            + [['back_leg_%s' % k, 'knee_%s' % k, 'ankle_%s' % k, 'foot_%s' % k] for k in ('left', 'right')])
    pet = Pet(name, source, 'head_angle', 4.0)
    s = Shape('body', 'waist', 'torso3', 'neck', [spine], ('ear_left', 'ear_right'), legs, twins=(('torso2', 'ftorso2'), ('torso3', 'ftorso3')))
    return pet, s


def espeon():
    """Espeon: the lilac cat with a forked tail."""
    pet, s = small('espeon', 'espeon', ['tail', 'tail2', 'tail3', 'tail4', 'tail5'])
    m = pet.m
    pet.collar('neck', (-2.4, 14.9, -8.6), (4.8, 1, 4.8), (-15, 0, 0), (0, 14.7, -8.9))
    rig = Rig(m, pet.base, s.legs, s.twins, s.follow)
    pet.add_clip('parado', idle(pet, s, rig, 6))
    f, m.gait_speed['andar'] = rig.gait(.8, 8.4, 2.2, .6, WALK, walking(s, .6, 6), ((25, -45), (20, -35, 30)))
    pet.add_clip('andar', f)
    f, m.gait_speed['correr'] = rig.gait(.42, 12.5, 4, .36, GALLOP, running(s, 1.6, 10, lift=(-6,)), ((40, -75), (35, -45, 40)))
    pet.add_clip('correr', f)
    pet.add_clip('sentado', sitting(pet, s, rig, 6.6, (70, -95, 85), 4, .3, 2, (10,), chest=-14, spread=10))
    biting(pet, s, reach=1.6)
    howling(pet, s, up=20)
    fainted(pet, s, rig, 6.5, 4, 3, ((60, -110), (70, -110, 60)))
    return report(pet, rig, s), .62


def umbreon():
    """Umbreon: the black dog with rings that shine in the dark."""
    pet, s = small('umbreon', 'umbreon', ['tail', 'tail2', 'tail3', 'tail4'])
    m = pet.m
    pet.collar('neck', (-2.4, 14.4, -8.5), (4.8, 1, 4.8), (-12, 0, 0), (0, 14.2, -8.8))
    rig = Rig(m, pet.base, s.legs, s.twins, s.follow)
    pet.add_clip('parado', idle(pet, s, rig, 6))
    f, m.gait_speed['andar'] = rig.gait(.8, 8.4, 2.2, .6, WALK, walking(s, .6, 7), ((25, -45), (20, -35, 30)))
    pet.add_clip('andar', f)
    f, m.gait_speed['correr'] = rig.gait(.42, 12.5, 4, .36, GALLOP, running(s, 1.6, 10, lift=(-14,)), ((40, -75), (35, -45, 40)))
    pet.add_clip('correr', f)
    pet.add_clip('sentado', sitting(pet, s, rig, 6.6, (70, -95, 85), 4, .3, 2, (10,), chest=-14, spread=10))
    biting(pet, s, reach=1.6)
    howling(pet, s, up=20)
    fainted(pet, s, rig, 6.5, 4, 3, ((60, -110), (70, -110, 60)))
    return report(pet, rig, s), .66


def litten():
    """Litten: the black kitten with red stripes. Its walk is the original one."""
    pet = Pet('litten', 'litten', 'head_angle', 8.0, UNUSED + '|claws')
    m = pet.m
    legs = [['leg_%s_%s%d' % (e, k, i) for i in (1, 2, 3)] for e in ('front', 'back') for k in ('left', 'right')]
    s = Shape('body', 'torso', 'chest', 'neck', [['tail1', 'tail2', 'tail3', 'tail4', 'tail5']], ('ear_left1', 'ear_right1'), legs,
              follow={'leg_front_left1': 'chest', 'leg_front_right1': 'chest'})
    pet.collar('neck', (-2.8, 9.3, -5.5), (5.6, 1.2, 4.6), (0, 0, 0), (0, 8.9, -5.8))
    rig = Rig(m, pet.base, s.legs, s.twins, s.follow)
    pet.add_clip('parado', pet.own('ground_idle', 8.0, 64))
    pet.add_clip('andar', pet.own('ground_walk', 1.3333, 24))
    m.gait_speed['andar'] = pet.stroll('ground_walk', s.legs, 1.3333)
    f, m.gait_speed['correr'] = rig.gait(.44, 8, 2.6, .4, GALLOP, running(s, .7, 9, .9, lift=(4,)), ((40, -60), (30, -60)))
    pet.add_clip('correr', f)
    pet.add_clip('sentado', sitting(pet, s, rig, 4.6, (75, -110), 2, .2, 2, (30,), lean=38, spread=10))
    biting(pet, s, reach=1.4)
    crying(pet)
    fainted(pet, s, rig, 4.2, 3, 2, ((60, -110), (70, -110)))
    return report(pet, rig, s), .8


ALL = {'lycanroc': lycanroc, 'arcanine': arcanine, 'ninetales': ninetales, 'espeon': espeon, 'umbreon': umbreon, 'litten': litten}
