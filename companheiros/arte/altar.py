"""Altar, ember and the marks on the floor of the Okami's temple. All drawn here, from nothing."""
import math

from nucleo import hash3, mix, noise, rgb, shade, smooth

STONE, GOLD, RED = rgb('#ece7dc'), rgb('#f0bf4c'), rgb('#d42a1e')
CLEAR = (0, 0, 0, 0)


def solid(c, alpha=255):
    return tuple(max(0, min(255, round(v))) for v in c) + (max(0, min(255, round(alpha))),)


def picture(size, fn):
    """fn(x, y) in texels, at their middle."""
    return [[fn(x + .5, y + .5) for x in range(size)] for y in range(size)]


def grain(c, x, y, seed, amount=.1):
    return shade(c, 1 + amount * (noise((x, y, seed), 2.2, seed) - .5) * 1.6 + amount * (hash3(int(x), int(y), seed) - .5))


def stone(x, y):
    """Pale blocks with a red wave across, like the marks of the fur."""
    if int(y) in (4, 10) and int(x) % 16 not in (3, 11):
        return solid(grain(shade(STONE, .8), x, y, 1))
    wave = 7.6 + 1.9 * math.sin((x - 1) * math.pi / 4)
    return solid(grain(RED if abs(y - wave) < .8 else STONE, x, y, 2))


def gold(x, y):
    edge = x < 1 or y < 1 or x > 15 or y > 15
    return solid(grain(shade(GOLD, .8 if edge else 1.03 - .012 * y), x, y, 3, .16))


def top(core, ray, shine):
    """The sun set in the stone: a round core and eight curved flames."""
    def fn(x, y):
        dx, dy = x - 8, y - 8
        r, a = math.hypot(dx, dy), math.atan2(dy, dx)
        if r < 2.9:
            return solid(mix(core, (255, 255, 255), shine * (1 - r / 2.9)))
        if r < 3.7:
            return solid(shade(GOLD, .72))
        turn = (a + .16 * (r - 3.7)) % (math.pi / 4) - math.pi / 8
        if r < 7.2 and abs(turn) * r < 1.25 * (7.6 - r) / 3.9:
            return solid(grain(ray, x, y, 4))
        return solid(grain(shade(STONE, .8 if max(abs(dx), abs(dy)) > 7 else 1), x, y, 5))
    return fn


TOPS = {'dormindo': (rgb('#a8662c'), rgb('#9c4a38'), 0), 'em_luta': (rgb('#ff8a1c'), rgb('#ff4a20'), .85), 'vencido': (rgb('#ffd75c'), rgb('#f0b43c'), .7)}


def ember(x, y):
    """A live coal of the sun in a claw of gold."""
    dx, dy = x - 8, y - 7
    r, a = math.hypot(dx, dy), math.atan2(dy, dx)
    if r < 3.6 + .5 * math.sin(3 * a + .6):
        heat = smooth(4.2, .4, r + 1.6 * (noise((x, y, 9), 1.6, 9) - .5))
        return solid(mix(rgb('#c8321a'), rgb('#ffb52e'), heat * 1.6) if heat < .62 else mix(rgb('#ffb52e'), rgb('#fff8d0'), (heat - .62) * 2.6))
    lick = 5.2 + 1.5 * math.sin(5 * a - 1)
    if dy < 1.5 and r < lick:
        return solid(rgb('#ff8f1f') if r < lick - .9 else rgb('#e8401a'))
    if dy > 1 and 4 <= r < 5.4 and abs(dx) > .9:
        return solid(shade(GOLD, 1.05 if dx < 0 else .8))
    if 11 < y < 14 and abs(dx) < 1.6:
        return solid(shade(GOLD, .95 if dx < 0 else .7))
    if 13 < y < 15 and abs(dx) < 3.1:
        return solid(shade(RED, 1 if dx < 0 else .8))
    return CLEAR


# The marks are white; the game gives them their color.

def rim(size=128):
    """A double ring with eight strokes that curl like the disc's fire."""
    def fn(x, y):
        dx, dy = (x - size / 2) / (size / 2), (y - size / 2) / (size / 2)
        r, a = math.hypot(dx, dy), math.atan2(dy, dx)
        if .945 < r < .995:
            return 255, 255, 255, 255
        if .885 < r < .905:
            return 255, 255, 255, 190
        turn = (a + 1.5 * (r - .885)) % (math.pi / 4) - math.pi / 8
        if .62 < r < .885 and abs(turn) < .16 * smooth(.6, .885, r):
            return 255, 255, 255, round(210 * smooth(.6, .8, r))
        return CLEAR
    return picture(size, fn)


def fill(size=64):
    def fn(x, y):
        r = math.hypot(x - size / 2, y - size / 2) / (size / 2)
        return (255, 255, 255, round(150 + 105 * smooth(.4, 1, r))) if r < .985 else CLEAR
    return picture(size, fn)


def lane(size=32):
    """An arrow; v goes down towards the back."""
    def fn(x, y):
        side = abs(x - size / 2) / (size / 2)
        if side > .92:
            return 255, 255, 255, 255
        tip = (y / size - .12 - .5 * side)
        return (255, 255, 255, 235) if 0 < tip < .22 else (255, 255, 255, 70)
    return picture(size, fn)


def crest(size=32):
    """Fire that runs with the wave, in the colors of the disc's."""
    fire = (rgb('#fff6c2'), rgb('#ffd34a'), rgb('#ff8f1f'), rgb('#e8401a'))

    def fn(x, y):
        up = 1 - y / size
        u = x / size
        high = .55 + .22 * math.sin(2 * math.pi * 2 * u) + .16 * math.sin(2 * math.pi * 5 * u + 1)
        if up > high:
            return CLEAR
        k = up / high
        return solid(fire[0] if k < .22 else fire[1] if k < .48 else fire[2] if k < .78 else fire[3], 240)
    return picture(size, fn)


MARKS = {'circulo': rim, 'cheio': fill, 'faixa': lane, 'onda': crest}


def altar_model(state):
    """A foot, a pillar and a table with the sun on it; four small horns of gold."""
    def box(a, b, sides, up=None, down=None):
        faces = {f: {'texture': '#' + sides} for f in ('north', 'south', 'west', 'east')}
        faces['up'], faces['down'] = {'texture': '#' + (up or sides)}, {'texture': '#' + (down or sides)}
        return {'from': list(a), 'to': list(b), 'faces': faces}

    boxes = [box((0, 0, 0), (16, 4, 16), 'pedra'), box((1, 4, 1), (15, 5, 15), 'ouro'), box((3, 5, 3), (13, 11, 13), 'pedra'),
             box((2, 10, 2), (14, 11, 14), 'ouro'), box((1, 11, 1), (15, 14, 15), 'pedra', 'sol')]
    for x in (0, 13):
        for z in (0, 13):
            boxes.append(box((x, 12, z), (x + 3, 16, z + 3), 'ouro'))
    boxes[-5]['faces']['up'] = {'texture': '#sol', 'uv': [0, 0, 16, 16]}
    if state == 'em_luta':
        boxes[-5]['faces']['up']['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    return {'parent': 'minecraft:block/block', 'textures': {
        'particle': 'soberania_companheiros:block/altar_do_sol_pedra', 'pedra': 'soberania_companheiros:block/altar_do_sol_pedra',
        'ouro': 'soberania_companheiros:block/altar_do_sol_ouro', 'sol': 'soberania_companheiros:block/altar_do_sol_' + state}, 'elements': boxes}


def files(write, png, mod):
    write('assets/%s/textures/block/altar_do_sol_pedra.png' % mod, png(picture(16, stone)))
    write('assets/%s/textures/block/altar_do_sol_ouro.png' % mod, png(picture(16, gold)))
    for state, look in TOPS.items():
        write('assets/%s/textures/block/altar_do_sol_%s.png' % (mod, state), png(picture(16, top(*look))))
        write('assets/%s/models/block/altar_do_sol_%s.json' % (mod, state), altar_model(state))
    write('assets/%s/blockstates/altar_do_sol.json' % mod, {'variants': {'estado=' + s: {'model': '%s:block/altar_do_sol_%s' % (mod, s)} for s in TOPS}})
    write('assets/%s/models/item/altar_do_sol.json' % mod, {'parent': '%s:block/altar_do_sol_em_luta' % mod})
    write('assets/%s/textures/item/brasa_do_sol.png' % mod, png(picture(16, ember)))
    write('assets/%s/models/item/brasa_do_sol.json' % mod, {'parent': 'minecraft:item/generated', 'textures': {'layer0': '%s:item/brasa_do_sol' % mod}})
    for name, draw in MARKS.items():
        write('assets/%s/textures/entity/marca/%s.png' % (mod, name), png(draw()))
    altar, boss = '%s:altar_do_sol' % mod, '%s:okami_chefe' % mod
    for tag in ('minecraft/tags/block/wither_immune', 'minecraft/tags/block/dragon_immune', 'minecraft/tags/block/features_cannot_replace', 'c/tags/block/relocation_not_supported'):
        write('data/%s.json' % tag, {'values': [altar]})
    # Not to be moved, kept, named, possessed, charmed or robbed by any other mod.
    for tag in ('c:bosses', 'c:capturing_not_supported', 'c:teleporting_not_supported', 'minecraft:fall_damage_immune', 'soberania:nao_jura_vassalagem',
                *('tensura:' + t for t in ('boss_for_hero', 'no_charisma', 'no_charm', 'no_fear', 'no_forced_move', 'no_forced_warp', 'no_mind_control', 'no_possession',
                                           'no_sacrifice', 'no_severance', 'no_skill_plunder', 'no_spiritual_damage', 'no_synthesise'))):
        space, name = tag.split(':')
        write('data/%s/tags/entity_type/%s.json' % (space, name), {'values': [boss]})
    # The mod gives it to everyone who fought.
    write('data/%s/advancement/vencer_okami.json' % mod, {'criteria': {'venceu': {'trigger': 'minecraft:impossible'}}})


# One kind of damage for each blow, so that whoever learns or resists blows does it one by one. The ones of light carry the effect of
# thorns: for Tensura they are not bodily blows. Difficulty is counted by the mod, only on the common part.
HITS = {
    'mordida': ('hurt', '%1$s foi abocanhado por %2$s', '%1$s was bitten by %2$s'),
    'investida': ('hurt', '%1$s foi atropelado por %2$s', '%1$s was run over by %2$s'),
    'varrida': ('hurt', '%1$s foi cortado pelo disco de %2$s', '%1$s was cut by the disc of %2$s'),
    'espada': ('thorns', '%1$s não viu a espada de %2$s cair', '%1$s did not see the sword of %2$s fall'),
    'onda': ('thorns', '%1$s não pulou a onda de %2$s', '%1$s did not jump over the wave of %2$s'),
    'estouro': ('thorns', '%1$s não quebrou o escudo de %2$s', '%1$s did not break the shield of %2$s'),
    'sol': ('thorns', '%1$s ficou fora da luz quando o sol de %2$s explodiu', '%1$s was out of the light when the sun of %2$s burst'),
    'calor': ('burning', '%1$s demorou demais na arena de %2$s', '%1$s took too long in the arena of %2$s'),
}


def hits(write, mod):
    for name, (effect, _, _) in HITS.items():
        write('data/%s/damage_type/%s.json' % (mod, name), {'message_id': '%s.%s' % (mod, name), 'scaling': 'never', 'exhaustion': 0.1, 'effects': effect})
    # No shield stops what comes from every side; the heat does not wear armor nor push.
    for tag, names in (('bypasses_shield', ('sol', 'calor')), ('bypasses_armor', ('calor',)), ('no_knockback', ('calor',)), ('no_impact', ('calor',))):
        write('data/minecraft/tags/damage_type/%s.json' % tag, {'values': ['%s:%s' % (mod, n) for n in names]})


# key -> Portuguese, English
TEXTS = {
    **{'death.attack.{}.' + name: (pt, en) for name, (_, pt, en) in HITS.items()},
    'block.{}.altar_do_sol': ('Altar do Sol', 'Altar of the Sun'),
    'item.{}.brasa_do_sol': ('Brasa do Sol', 'Sun Ember'),
    'item.{}.brasa_do_sol.dono': ('Conquistada por %s', 'Won by %s'),
    'item.{}.brasa_do_sol.uso': ('Ofereça ao Okami que você venceu.', 'Offer it to the Okami you have beaten.'),
    'entity.{}.okami_chefe': ('Okami', 'Okami'),
    'entity.{}.orbe_solar': ('Orbe Solar', 'Sun Orb'),
    'entity.{}.marca_solar': ('Marca Solar', 'Sun Mark'),
    'mensagem.{}.acordou': ('O Okami acordou.', 'The Okami is awake.'),
    'mensagem.{}.quebre_o_escudo': ('Quebre o escudo antes que ele exploda!', 'Break the shield before it bursts!'),
    'mensagem.{}.va_para_a_luz': ('O sol vai explodir: corra para um círculo azul!', 'The sun is about to burst: run to a blue circle!'),
    'mensagem.{}.esquentando': ('A arena começa a esquentar. Acabe logo com isso!', 'The arena is heating up. Finish it soon!'),
    'mensagem.{}.fora_da_arena': ('Ele só sente os golpes de quem está na arena.', 'It only feels the blows of those in the arena.'),
    'mensagem.{}.arena_intocavel': ('Durante a luta, nada se põe nem se quebra na arena.', 'During the fight, nothing is placed or broken in the arena.'),
    'mensagem.{}.rendeu': ('O Okami se rendeu. Ofereça a ele a sua Brasa do Sol.', 'The Okami has surrendered. Offer it your Sun Ember.'),
    'mensagem.{}.descansando': ('O altar descansa. Volte em %s min.', 'The altar rests. Come back in %s min.'),
    'mensagem.{}.ofereca_a_brasa': ('Ofereça a sua Brasa do Sol a ele.', 'Offer it your Sun Ember.'),
    'mensagem.{}.so_quem_venceu': ('Ele só segue quem o venceu.', 'It only follows those who have beaten it.'),
    'mensagem.{}.brasa_de_outro': ('Esta brasa é de outra pessoa.', 'This ember belongs to someone else.'),
    'mensagem.{}.aceitou': ('O Okami aceitou a brasa e agora é seu.', 'The Okami took the ember and is now yours.'),
}
