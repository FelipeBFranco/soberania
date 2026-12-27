"""Poses, gaits and gear for models that come with their own skeleton. Same space and signs as nucleo.py: a positive
rotation about x lifts the nose, swings a foot forward and lowers a tail."""
import math

from nucleo import Bone, add, apply, compose, around, mat_rot, mul, sub

WALK = (0.25, 0.75, 0.0, 0.5)    # front left, front right, hind left, hind right: a lateral sequence
TROT = (0.5, 0.0, 0.0, 0.5)
GALLOP = (0.5, 0.62, 0.0, 0.12)


def wave(p, amp=1.0, shift=0.0, times=1):
    return amp * math.sin(2 * math.pi * (p * times + shift))


def transpose(m):
    return tuple(tuple(m[j][i] for j in range(3)) for i in range(3))


def put(pose, bone, rot=(0, 0, 0), pos=(0, 0, 0)):
    """Adds to what the pose already has for the bone."""
    r, t, *k = pose.get(bone, ((0, 0, 0), (0, 0, 0)))
    pose[bone] = (add(r, rot), add(t, pos), *k)


class Rig:
    """legs: front left, front right, hind left, hind right, each a chain of bones that ends in the paw.
    twins: bones that must turn together. follow: bone -> bone of the trunk that carries it, when it is not its parent."""

    def __init__(self, m, base, legs, twins=(), follow=None):
        self.m, self.base, self.legs, self.twins, self.follow = m, base, legs, twins, follow or {}
        self.rest = m.transforms(base)
        self.feet = []
        for chain in legs:
            t = self.rest[chain[-1]]
            self.feet.append((apply(t, m.bones[chain[-1]].pivot), self.tilt(t)))
        self.worst, self.slips = 0.0, []

    @staticmethod
    def tilt(t):
        """Pitch of a paw, in degrees."""
        f = mul(t[0], (0, 0, -1))
        return math.degrees(math.atan2(f[1], -f[2]))

    def settle(self, pose):
        """Copies the turn of each bone to its twin and carries along what hangs from the trunk."""
        for a, b in self.twins:
            r = sub(pose.get(a, ((0, 0, 0),))[0], self.base.get(a, ((0, 0, 0),))[0])
            put(pose, b, r)
        if self.follow:
            world = self.m.transforms(pose)
            for bone, trunk in self.follow.items():
                b = self.m.bones[bone]
                here, was, parent = world[trunk], self.rest[trunk], world[b.parent]
                p = apply(self.rest[b.parent], b.pivot)
                local = mul(transpose(was[0]), sub(p, was[1]))
                put(pose, bone, pos=mul(transpose(parent[0]), sub(apply(here, local), apply(parent, b.pivot))))

    def reach(self, pose, leg, spot, tilt, prior, loose=.02, down=True):
        """Bends one leg until the paw is at the spot (y, z) with the given pitch, staying close to the prior angles."""
        m, chain = self.m, self.legs[leg]
        root = m.transforms(pose)[m.bones[chain[0]].parent]
        start = [pose.get(b, ((0, 0, 0), (0, 0, 0))) for b in chain]
        n = len(chain)
        prior = list(prior) + [0] * (n - len(prior))
        weight = [loose] * (n - 1) + [.001]

        def error(x):
            t = root
            for b, s, a in zip(chain, start, x):
                b = m.bones[b]
                local = around(mat_rot(*add(add(b.rot, s[0]), (a, 0, 0))), b.pivot)
                t = compose(t, (local[0], add(local[1], s[1])))
            p = apply(t, m.bones[chain[-1]].pivot)
            turn = (self.tilt(t) - tilt + 180) % 360 - 180
            return [p[1] - spot[0], p[2] - spot[1], turn * .1] + [w * (a - c) for w, a, c in zip(weight, x, prior)]

        x = list(prior)
        for _ in range(14):
            e = error(x)
            jac = []
            for i in range(n):
                y = list(x)
                y[i] += .5
                jac.append([(a - b) / .5 for a, b in zip(error(y), e)])
            left = [[sum(p * q for p, q in zip(jac[i], jac[j])) + (1e-5 if i == j else 0) for j in range(n)] for i in range(n)]
            step = solve(left, [-sum(p * q for p, q in zip(jac[i], e)) for i in range(n)])
            big = max(1.0, max(abs(s) for s in step) / 25)
            x = [a + s / big for a, s in zip(x, step)]
        e = error(x)
        if down:
            self.worst = max(self.worst, math.hypot(e[0], e[1]))
        for b, a in zip(chain, x):
            put(pose, b, (a, 0, 0))

    def stand(self, pose):
        """Keeps the four paws where they are in the base pose."""
        self.settle(pose)
        for i, (p, tilt) in enumerate(self.feet):
            self.reach(pose, i, (p[1], p[2]), tilt, (0,) * len(self.legs[i]))
        return pose

    def gait(self, seconds, stride, lift, stance, phases, body, fold, shift=(0, 0), samples=24, toe=38, length=3.5):
        """body(phase, pose) moves everything but the legs. fold: how much each joint of a front and of a hind leg folds in
        the air; length is that of a paw from its joint. Returns the frames and the speed in blocks per second."""
        frames, self.worst = [], 0.0
        for i in range(samples + 1):
            p, pose = i / samples % 1, dict(self.base)
            body(p, pose)
            self.settle(pose)
            for k, ((x, y, z), tilt) in enumerate(self.feet):
                q = (p + phases[k]) % 1
                mid = shift[k // 2]
                if q < stance:
                    forward, up, roll = stride * (.5 - q / stance), 0, 0
                    push = max(0, (q / stance - .75) / .25)
                    up, roll = lift * .12 * push * push, -toe * .45 * push
                else:
                    t = (q - stance) / (1 - stance)
                    forward = stride * (-.5 + t * t * (3 - 2 * t))
                    up = lift * (math.sin(math.pi * t ** .8) + .12 * (1 - t) ** 3)
                    roll = -toe * (.45 * (1 - t) ** 2 + math.sin(math.pi * t ** .7) * (1 - t * .6))
                up = max(up, length * math.sin(math.radians(max(0, -roll))))  # the toes never dig in
                air = 0 if q < stance else math.sin(math.pi * (q - stance) / (1 - stance))
                prior = [a * air for a in fold[k // 2]]
                self.reach(pose, k, (y + up, z - forward - mid), tilt + roll, prior, down=q < stance)
            frames.append((seconds * i / samples, pose))
        self.slips.append(round(self.worst, 2))
        return frames, stride / (stance * seconds) / 16


def solve(a, b):
    """Gauss elimination."""
    n = len(b)
    a = [row[:] + [v] for row, v in zip(a, b)]
    for i in range(n):
        k = max(range(i, n), key=lambda r: abs(a[r][i]))
        a[i], a[k] = a[k], a[i]
        for r in range(i + 1, n):
            f = a[r][i] / a[i][i]
            a[r] = [x - f * y for x, y in zip(a[r], a[i])]
    x = [0.0] * n
    for i in reversed(range(n)):
        x[i] = (a[i][n] - sum(a[i][j] * x[j] for j in range(i + 1, n))) / a[i][i]
    return x


# ---------------------------------------------------------------- skeleton surgery

def drop(m, wanted):
    """Removes the bones for which wanted(name) is true, and everything under them."""
    gone = set()
    for name, b in m.bones.items():
        if b.parent in gone or wanted(name):
            gone.add(name)
    for name in gone:
        del m.bones[name]
    return gone


def wrap(m, bone, name):
    """Puts a new bone between one bone and all it holds, cubes included, so that code can turn it freely."""
    b = m.bones[bone]
    new = Bone(name, bone, b.pivot, (0, 0, 0))
    new.cubes, b.cubes = b.cubes, []
    out = {}
    for k, v in m.bones.items():
        if v.parent == bone:
            v.parent = name
        out[k] = v
        if k == bone:
            out[name] = new
    m.bones = out


def lowest(m, pose, under=None):
    """Lowest point of the model, or of what hangs from one bone, and whose it is."""
    world = m.transforms(pose)

    def counts(b):
        while under and b and b != under:
            b = m.bones[b].parent
        return b is not None

    return min((apply(compose(world[b.name], around(mat_rot(*c.rot), c.pivot)), c.corner((x, y, z)))[1], b.name)
               for b in m.bones.values() if counts(b.name) for c in b.cubes for x in (0, 1) for y in (0, 1) for z in (0, 1))


# ---------------------------------------------------------------- frames to tracks

def thin(keys, slack):
    """Drops the keys that a straight line between their neighbors already gives."""
    if len(keys) < 3:
        return keys
    (t0, a), (t1, b) = keys[0], keys[-1]
    worst, at = 0, None
    for i in range(1, len(keys) - 1):
        t, v = keys[i]
        f = (t - t0) / (t1 - t0)
        e = max(abs(v[k] - a[k] - (b[k] - a[k]) * f) for k in range(3))
        if e > worst:
            worst, at = e, i
    if worst <= slack:
        return [keys[0], keys[-1]]
    return thin(keys[:at + 1], slack)[:-1] + thin(keys[at:], slack)


def clip(frames, bones, loop=True):
    """frames: (time, pose). Every bone listed gets a track, so that changing animations never leaves one behind."""
    tracks = {}
    for b in bones:
        j = {}
        for i, (kind, still, slack) in enumerate((('rot', (0, 0, 0), .06), ('pos', (0, 0, 0), .008), ('scale', (1, 1, 1), .003))):
            keys = [(t, (tuple(p[b]) + ((1, 1, 1),))[i] if b in p else still) for t, p in frames]
            keys = thin(keys, slack)
            if len(keys) == 2 and max(abs(keys[0][1][k] - keys[1][1][k]) for k in range(3)) <= slack:
                keys = keys[:1]
            if kind == 'rot' or any(k[1] != still for k in keys):
                j[kind] = keys
        tracks[b] = j
    return {'len': frames[-1][0], 'loop': loop, 'bones': tracks}
