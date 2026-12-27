"""Writes models, textures, animations and the small data files of the companions into src/main/resources.

Usage: python3.12 -I arte/gerar.py. Six pets are adapted from arte/cobblemon (see CREDITOS.md); the rest is our own."""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import adaptados  # noqa: E402
import alvorada  # noqa: E402
from nucleo import dump, png  # noqa: E402

MOD = 'soberania_companheiros'
RES = os.path.join(HERE, '..', 'src', 'main', 'resources')
WOLF_SCALE = 1.05

# weight, most in a group, biome tags. The game's sheep have weight 12.
SPAWNS = {
    'serrano': (3, 2, ['#c:is_mountain/slope', '#c:is_windswept', '#minecraft:is_hill']),
    'braseiro': (3, 2, ['#c:is_badlands', '#c:is_savanna', '#minecraft:is_badlands']),
    'leque': (3, 2, ['#c:is_plains', '#c:is_savanna']),
    'lilas': (4, 2, ['#c:is_floral', '#c:is_birch_forest', '#c:is_swamp']),
    'vagalume': (4, 2, ['#c:is_taiga', '#c:is_snowy_plains', '#minecraft:is_taiga']),
    'pimenta': (4, 2, ['#c:is_jungle', '#minecraft:is_jungle']),
    'alvorada': (1, 1, ['#c:is_mountain/peak', '#c:is_magical', 'minecraft:cherry_grove', 'minecraft:meadow']),
}
NAMES = {
    'serrano': ('Serrano', 'Highland Hound'), 'braseiro': ('Braseiro', 'Brazier Hound'), 'leque': ('Leque', 'Fantail Hound'),
    'lilas': ('Lilás', 'Lilac Cat'), 'vagalume': ('Vagalume', 'Firefly Hound'), 'pimenta': ('Pimenta', 'Pepper Cat'),
    'alvorada': ('Alvorada', 'Daybreak Wolf'),
}


def nameless(m):
    """The outermost bone of the originals carries the name of the creature; here it is just the root."""
    bones = {}
    for old, b in m.bones.items():
        if b.parent is None:
            top, b.name = old, 'raiz'
        bones[b.name] = b
    for b in bones.values():
        if b.parent == top:
            b.parent = 'raiz'
    m.bones = bones
    for a in m.anims.values():
        a['bones'] = {'raiz' if k == top else k: v for k, v in a['bones'].items()}
    return m


def everything():
    """name -> (model, scale in the game)."""
    out = {}
    for name, build in adaptados.ALL.items():
        pet, scale = build()
        out[name] = nameless(pet.finish()), scale
        if hasattr(pet, 'seat'):
            out[name][0].seat = pet.seat
    out['alvorada'] = alvorada.alvorada()[0], WOLF_SCALE
    return out


def write(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(data, bytes):
        with open(path, 'wb') as f:
            f.write(data)
        return
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')


def main():
    pets = everything()
    for name, (m, scale) in {**pets, **{k: (v()[0], 1) for k, v in alvorada.LIGHTS.items()}}.items():
        for kind, data in (('geo', m.geo()), ('animation', m.animation())):
            folder = os.path.join(RES, 'assets', MOD, 'geo' if kind == 'geo' else 'animations', 'entity')
            os.makedirs(folder, exist_ok=True)
            dump(os.path.join(folder, name + '.' + kind + '.json'), data)
        write('assets/%s/textures/entity/%s.png' % (MOD, name), png(m.tex))
        glows = m.has_glow and name in pets
        if glows:
            write('assets/%s/textures/entity/%s_glowmask.png' % (MOD, name), png(m.glow))
        # What Species.java needs to know, in blocks and blocks per second.
        seat = ', assento a %.2f, %.2f para trás' % tuple(v * scale / 16 for v in m.seat) if hasattr(m, 'seat') else ''
        print(name, '%dx%d' % (m.width, m.height), 'escala', scale, 'brilho' if glows else '', ', '.join('%s %.2f' % (k, v * scale) for k, v in m.gait_speed.items()) + seat)
    pt, en = {}, {}
    for name, (p, e) in NAMES.items():
        pt['entity.%s.%s' % (MOD, name)], en['entity.%s.%s' % (MOD, name)] = p, e
        pt['item.%s.ovo_de_%s' % (MOD, name)], en['item.%s.ovo_de_%s' % (MOD, name)] = 'Ovo de ' + p, e + ' Spawn Egg'
        write('assets/%s/models/item/ovo_de_%s.json' % (MOD, name), {'parent': 'minecraft:item/template_spawn_egg'})
        weight, most, tags = SPAWNS[name]
        write('data/%s/tags/worldgen/biome/nasce/%s.json' % (MOD, name), {'values': [{'id': t, 'required': False} for t in tags]})
        write('data/%s/neoforge/biome_modifier/%s.json' % (MOD, name), {
            'type': 'neoforge:add_spawns', 'biomes': '#%s:nasce/%s' % (MOD, name),
            'spawners': {'type': '%s:%s' % (MOD, name), 'weight': weight, 'minCount': 1, 'maxCount': most}})
    for key, p, e in (('espada_solar', 'Espada Solar', 'Sun Sword'), ('escudo_solar', 'Escudo Solar', 'Sun Shield')):
        pt['entity.%s.%s' % (MOD, key)], en['entity.%s.%s' % (MOD, key)] = p, e
    write('assets/%s/lang/pt_br.json' % MOD, pt)
    write('assets/%s/lang/en_us.json' % MOD, en)
    write('data/%s/tags/item/comida_de_canino.json' % MOD, {'values': ['minecraft:bone', '#minecraft:meat']})
    write('data/%s/tags/item/comida_de_felino.json' % MOD, {'values': ['#minecraft:cat_food', 'minecraft:cooked_cod', 'minecraft:cooked_salmon', 'minecraft:tropical_fish']})


if __name__ == '__main__':
    main()
