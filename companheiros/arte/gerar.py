"""Writes models, textures, animations and the small data files of the companions into src/main/resources.

Usage: python3.12 -I arte/gerar.py. Six pets are adapted from arte/cobblemon (see CREDITOS.md); the rest is our own."""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import adaptados  # noqa: E402
import okami  # noqa: E402
import altar  # noqa: E402
import chefe  # noqa: E402
from nucleo import dump, png  # noqa: E402

MOD = 'soberania_companheiros'
RES = os.path.join(HERE, '..', 'src', 'main', 'resources')
WOLF_SCALE = 1.05

# weight, most in a group, homes: biome tags and, for the biomes of mods that no fitting tag has, their names. The game's sheep have
# weight 12, and all the animals of the pack in one biome add up to about 110. How many chunks take each one is in Species.java and in
# the config. These are the ones made with new land; in the wild one mostly meets those of Meetings.java, that live in the same homes.
# The Okami is not here: it only comes from its temple.
B, R, A, T, M = 'biomeswevegone:', 'regions_unexplored:', 'ars_elemental:', 'tensura:', 'mortal_cultivation:'
SPAWNS = {
    'lycanroc': (2, 2, ['#c:is_mountain/slope', '#c:is_mountain/peak', '#c:is_windswept', '#minecraft:is_hill', '#minecraft:is_mountain',
                        B + 'dacite_ridges', B + 'howling_peaks', B + 'canadian_shield', B + 'shattered_glacier', R + 'mountains', R + 'arid_mountains',
                        R + 'spires', R + 'chalk_cliffs', R + 'towering_cliffs', R + 'pine_slopes', R + 'icy_heights', R + 'highland_fields']),
    'arcanine': (2, 2, ['#c:is_badlands', '#c:is_savanna', '#c:is_desert', '#minecraft:is_badlands', '#minecraft:is_savanna', 'minecraft:desert',
                        B + 'atacama_outback', B + 'mojave_desert', B + 'windswept_desert', R + 'joshua_desert', R + 'saguaro_desert', R + 'outback', A + 'blazing_forest']),
    'ninetales': (2, 2, ['#c:is_plains', '#c:is_savanna', B + 'orchard', B + 'zelkova_forest', B + 'red_rock_valley', R + 'autumnal_maple_forest', R + 'maple_forest',
                         R + 'deciduous_forest', R + 'orchard', R + 'temperate_grove', T + 'miasmic_plains']),
    'espeon': (2, 2, ['#c:is_floral', '#c:is_birch_forest', '#c:is_swamp', 'minecraft:forest', 'minecraft:cherry_grove', B + 'skyris_vale', B + 'sakura_grove',
                      B + 'temperate_grove', R + 'alpha_grove', R + 'magnolia_woodland', R + 'willow_forest', R + 'silver_birch_forest', R + 'mauve_hills',
                      'ars_nouveau:archwood_forest', A + 'cascading_forest', A + 'flashing_forest', 'integrateddynamics:meneglin', 'hexerei:willow_swamp', M + 'spirit_forest']),
    'umbreon': (2, 2, ['#c:is_taiga', '#c:is_snowy_plains', '#minecraft:is_taiga', '#c:is_dark_forest', 'minecraft:dark_forest', 'minecraft:ice_spikes', B + 'aspen_boreal',
                       B + 'black_forest', B + 'cika_woods', B + 'coniferous_forest', B + 'frosted_coniferous_forest', B + 'ebony_woods', B + 'forgotten_forest',
                       B + 'overgrowth_woodlands', B + 'redwood_thicket', B + 'weeping_witch_forest', R + 'cold_boreal_taiga', R + 'cold_deciduous_forest',
                       R + 'frozen_pine_taiga', R + 'ashen_woodland', T + 'ancient_forest']),
    'litten': (2, 2, ['#c:is_jungle', '#minecraft:is_jungle', R + 'bamboo_forest', R + 'tropics', R + 'eucalyptus_forest', A + 'flourishing_forest']),
}
# Power (EP) each one is born with, for Tensura: a direwolf has some 4,000 and a blade tiger some 11,000. The same as in Species.java.
POWER = {'lycanroc': 9000, 'arcanine': 10000, 'ninetales': 9000, 'espeon': 6000, 'umbreon': 6000, 'litten': 6000, 'okami': 60000}
# The own blow of each one, as a kind of damage: effect, tags, how the dead are told of.
BLOWS = {
    'pedras': ('hurt', (), '%1$s foi erguido pelas pedras de %2$s', '%1$s was thrown up by the stones of %2$s'),
    'fogo': ('burning', ('is_fire',), '%1$s virou cinza no sopro de %2$s', '%1$s was burnt to ashes by the breath of %2$s'),
    'fogo_azul': ('burning', ('is_fire',), '%1$s não escapou das nove chamas de %2$s', '%1$s did not escape the nine flames of %2$s'),
    'psiquico': ('hurt', ('bypasses_armor',), '%1$s teve a mente quebrada por %2$s', '%1$s had their mind broken by %2$s'),
    'luar': ('hurt', (), '%1$s se apagou no luar de %2$s', '%1$s faded in the moonlight of %2$s'),
    'brasa': ('burning', ('is_fire',), '%1$s engoliu a brasa de %2$s', '%1$s swallowed the ember of %2$s'),
}
# The same in every language.
NAMES = {'lycanroc': 'Lycanroc', 'arcanine': 'Arcanine', 'ninetales': 'Ninetales', 'espeon': 'Espeon', 'umbreon': 'Umbreon', 'litten': 'Litten', 'okami': 'Okami'}


def nameless(m):
    """Every model has the same name for its outermost bone."""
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
    out['okami'] = okami.okami()[0], WOLF_SCALE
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
    for name, (m, scale) in {**pets, **{k: (v()[0], 1) for k, v in okami.LIGHTS.items()}}.items():
        for kind, data in (('geo', m.geo()), ('animation', m.animation())):
            folder = os.path.join(RES, 'assets', MOD, 'geo' if kind == 'geo' else 'animations', 'entity')
            os.makedirs(folder, exist_ok=True)
            dump(os.path.join(folder, name + '.' + kind + '.json'), data)
        write('assets/%s/textures/entity/%s.png' % (MOD, name), png(m.tex))
        glows = m.has_glow and name in pets
        if glows:
            write('assets/%s/textures/entity/%s_glowmask.png' % (MOD, name), png(m.glow))
        if name == 'okami':
            # The one of the temple: the same paint, but the marks and the hoops of the disc also shine.
            write('assets/%s/textures/entity/okami_chefe.png' % MOD, png(m.tex))
            write('assets/%s/textures/entity/okami_chefe_glowmask.png' % MOD, png(chefe.shine(m)))
        # What Species.java needs to know, in blocks and blocks per second.
        seat = ', assento a %.2f, %.2f para trás' % tuple(v * scale / 16 for v in m.seat) if hasattr(m, 'seat') else ''
        print(name, '%dx%d' % (m.width, m.height), 'escala', scale, 'brilho' if glows else '', ', '.join('%s %.2f' % (k, v * scale) for k, v in m.gait_speed.items()) + seat)
    pt, en = {}, {}
    for name, shown in NAMES.items():
        pt['entity.%s.%s' % (MOD, name)], en['entity.%s.%s' % (MOD, name)] = shown, shown
        pt['item.%s.ovo_de_%s' % (MOD, name)], en['item.%s.ovo_de_%s' % (MOD, name)] = 'Ovo de ' + shown, shown + ' Spawn Egg'
        write('assets/%s/models/item/ovo_de_%s.json' % (MOD, name), {'parent': 'minecraft:item/template_spawn_egg'})
        if name not in SPAWNS:
            continue
        weight, most, tags = SPAWNS[name]
        write('data/%s/tags/worldgen/biome/nasce/%s.json' % (MOD, name), {'values': [{'id': t, 'required': False} for t in tags]})
        write('data/%s/neoforge/biome_modifier/%s.json' % (MOD, name), {
            'type': 'neoforge:add_spawns', 'biomes': '#%s:nasce/%s' % (MOD, name),
            'spawners': {'type': '%s:%s' % (MOD, name), 'weight': weight, 'minCount': 1, 'maxCount': most}})
    for key, p, e in (('espada_solar', 'Espada Solar', 'Sun Sword'), ('escudo_solar', 'Escudo Solar', 'Sun Shield')):
        pt['entity.%s.%s' % (MOD, key)], en['entity.%s.%s' % (MOD, key)] = p, e
    for key, (p, e) in altar.TEXTS.items():
        pt[key.format(MOD)], en[key.format(MOD)] = p, e
    altar.files(write, png, MOD)
    altar.hits(write, MOD)
    pierce = []
    for key, (effect, tags, p, e) in BLOWS.items():
        name = 'companheiro_' + key
        write('data/%s/damage_type/%s.json' % (MOD, name), {'message_id': '%s.%s' % (MOD, name), 'scaling': 'never', 'exhaustion': 0.1, 'effects': effect})
        pt['death.attack.%s.%s' % (MOD, name)], en['death.attack.%s.%s' % (MOD, name)] = p, e
        pierce += ['%s:%s' % (MOD, name)] if 'bypasses_armor' in tags else []
    write('data/minecraft/tags/damage_type/is_fire.json', {'values': ['%s:companheiro_%s' % (MOD, k) for k, v in BLOWS.items() if 'is_fire' in v[1]]})
    write('data/minecraft/tags/damage_type/bypasses_armor.json', {'values': ['%s:calor' % MOD] + pierce})
    pt['mensagem.%s.desmaiou' % MOD], en['mensagem.%s.desmaiou' % MOD] = '%s caiu desmaiado e se levanta em %s s', '%s fainted and gets up in %s s'
    for i, (p, e) in enumerate([('ao norte', 'north'), ('a nordeste', 'northeast'), ('a leste', 'east'), ('a sudeste', 'southeast'), ('ao sul', 'south'), ('a sudoeste', 'southwest'), ('a oeste', 'west'), ('a noroeste', 'northwest')]):
        pt['mensagem.%s.encontro.%d' % (MOD, i)], en['mensagem.%s.encontro.%d' % (MOD, i)] = 'Um chamado %s: há um %%s por perto' % p, 'A call from the %s: there is a %%s nearby' % e
    for name, power in POWER.items():
        write('data/%s/entity_existence/%s.json' % (MOD, name), {'type': '%s:%s' % (MOD, name), 'min_aura': power * 4 // 10, 'max_aura': power // 2,
              'min_magicule': power * 4 // 10, 'max_magicule': power // 2, 'spiritualHealth': 1000 if name == 'okami' else 300})
    # Killing one gives no power: nobody should breed them for that.
    write('data/tensura/tags/entity_type/ep_drop_excluded.json', {'values': ['%s:%s' % (MOD, n) for n in POWER]})
    maybe = lambda *ids: {'values': [{'id': i, 'required': False} for i in ids]}
    write('data/%s/tags/entity_type/poupados.json' % MOD, maybe('minecraft:villager', 'minecraft:wandering_trader', 'minecolonies:citizen', 'minecolonies:visitor', 'soberania:npc'))
    write('data/%s/tags/block/chao_de_encontro.json' % MOD, maybe('#minecraft:animals_spawnable_on', '#minecraft:dirt', '#minecraft:sand', '#minecraft:base_stone_overworld',
          '#minecraft:terracotta', '#minecraft:badlands_terracotta', 'minecraft:gravel', 'minecraft:snow_block', 'minecraft:calcite', 'minecraft:sandstone', 'minecraft:red_sandstone'))
    write('assets/%s/lang/pt_br.json' % MOD, pt)
    write('assets/%s/lang/en_us.json' % MOD, en)
    write('data/%s/tags/item/comida_de_canino.json' % MOD, {'values': ['minecraft:bone', '#minecraft:meat']})
    write('data/%s/tags/item/comida_de_felino.json' % MOD, {'values': ['#minecraft:cat_food', 'minecraft:cooked_cod', 'minecraft:cooked_salmon', 'minecraft:tropical_fish']})


if __name__ == '__main__':
    main()
