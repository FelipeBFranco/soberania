"""Dados dos metais do reino no soberania_bridge: modelos, etiquetas, quedas, receitas sem item de outro mod e textos.
As receitas que pedem tecnologia, magia e reino ficam em kubejs/server_scripts/niveis.js. Uso: python tools/gerar_niveis.py"""
import json, os, shutil
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'bridge/src/main/resources/')
METAIS = {'stiflerita': ('Stiflerita', 'Stiflerite', 'bruta', 'minecraft:deepslate'), 'velarita': ('Velarita', 'Velarite', 'bruta', 'minecraft:netherrack'), 'soberanio': ('Soberânio', 'Sovereignium', 'bruto', 'minecraft:end_stone')}
FERRAMENTAS = {'espada': ('Espada', 'Sword', 'sword', 'swords'), 'picareta': ('Picareta', 'Pickaxe', 'pickaxe', 'pickaxes'), 'machado': ('Machado', 'Axe', 'axe', 'axes'), 'pa': ('Pá', 'Shovel', 'shovel', 'shovels'), 'enxada': ('Enxada', 'Hoe', 'hoe', 'hoes')}
ARMADURA = {'elmo': ('Elmo', 'Helmet', 'helmet', 'head_armor'), 'peitoral': ('Peitoral', 'Chestplate', 'chestplate', 'chest_armor'), 'calca': ('Calça', 'Leggings', 'leggings', 'leg_armor'), 'botas': ('Botas', 'Boots', 'boots', 'foot_armor')}
S = 'soberania:'
pt, en, etiquetas = {}, {}, {}


def grava(caminho, dados):
    os.makedirs(os.path.dirname(R + caminho), exist_ok=True)
    with open(R + caminho, 'w', encoding='utf-8') as f: json.dump(dados, f, ensure_ascii=False, indent=2); f.write('\n')


def etiqueta(tipo, nome, *valores): etiquetas.setdefault((tipo, nome), []).extend(valores)


def receita(nome, dados): grava(f'data/soberania/recipe/niveis/{nome}.json', dados)


def item(nome, p, e, mao=False, textura=None):
    pt[f'item.soberania.{nome}'], en[f'item.soberania.{nome}'] = p, e
    grava(f'assets/soberania/models/item/{nome}.json', {'parent': 'minecraft:item/' + ('handheld' if mao else 'generated'), 'textures': {'layer0': textura or f'soberania:item/{nome}'}})


def bloco(nome, p, e, modelo, queda):
    pt[f'block.soberania.{nome}'], en[f'block.soberania.{nome}'] = p, e
    grava(f'assets/soberania/blockstates/{nome}.json', {'variants': {'': {'model': f'soberania:block/{nome}'}}})
    grava(f'assets/soberania/models/block/{nome}.json', modelo); grava(f'assets/soberania/models/item/{nome}.json', {'parent': f'soberania:block/{nome}'})
    grava(f'data/soberania/loot_table/blocks/{nome}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [queda]}]})
    etiqueta('block', 'minecraft:mineable/pickaxe', S + nome)


def minerio(rocha, veio):
    """A pedra é a do jogo (muda com o pacote de texturas de cada um); por cima, só o nosso veio, com brilho próprio."""
    faces = ['north', 'south', 'east', 'west', 'up', 'down']
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'rocha': rocha, 'veio': veio, 'particle': rocha}, 'elements': [
        {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {f: {'texture': '#rocha', 'cullface': f} for f in faces}},
        {'from': [0, 0, 0], 'to': [16, 16, 16], 'shade': False, 'neoforge_data': {'block_light': 7, 'sky_light': 7}, 'faces': {f: {'texture': '#veio', 'cullface': f} for f in faces}}]}


ordem = list(METAIS)
for i, (m, (p, e, genero, rocha)) in enumerate(METAIS.items()):
    bruto, lingote, macico, ore, decreto = f'{m}_{genero}', f'lingote_de_{m}', f'bloco_de_{m}', f'minerio_de_{m}', f'decreto_de_{m}'
    item(bruto, f'{p} {"Bruto" if genero == "bruto" else "Bruta"}', f'Raw {e}'); item(lingote, f'Lingote de {p}', f'{e} Ingot'); item(decreto, f'Decreto Imperial: {p}', f'Imperial Decree: {e}')
    toque = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
    bloco(ore, f'Minério de {p}', f'{e} Ore', minerio(rocha.replace(':', ':block/'), f'soberania:block/veio_de_{m}'), {'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': S + ore, 'conditions': [toque]},
        {'type': 'minecraft:item', 'name': S + bruto, 'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'function': 'minecraft:explosion_decay'}]}]})
    bloco(macico, f'Bloco de {p}', f'Block of {e}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'soberania:block/{macico}'}}, {'type': 'minecraft:item', 'name': S + macico, 'conditions': [{'condition': 'minecraft:survives_explosion'}]})
    etiqueta('block', f'soberania:veio_de_{m}', rocha)
    for tipo in ('block', 'item'):
        etiqueta(tipo, 'c:ores', f'#c:ores/{m}'); etiqueta(tipo, f'c:ores/{m}', S + ore); etiqueta(tipo, 'c:storage_blocks', f'#c:storage_blocks/{m}'); etiqueta(tipo, f'c:storage_blocks/{m}', S + macico)
    etiqueta('item', 'c:raw_materials', f'#c:raw_materials/{m}'); etiqueta('item', f'c:raw_materials/{m}', S + bruto); etiqueta('item', 'c:ingots', f'#c:ingots/{m}'); etiqueta('item', f'c:ingots/{m}', S + lingote)
    etiqueta('block', 'minecraft:beacon_base_blocks', S + macico); etiqueta('item', 'minecraft:beacon_payment_items', S + lingote); etiqueta('block', 'minecraft:needs_diamond_tool', S + macico)
    # Quem não consegue tirar este minério: tudo que está abaixo da netherita e, dos nossos para cima, o metal que vem antes.
    for baixo in ('wooden', 'stone', 'iron', 'gold', 'diamond') + (('netherite',) if i else ()): etiqueta('block', f'minecraft:incorrect_for_{baixo}_tool', S + ore)
    etiquetas.setdefault(('block', f'soberania:incorrect_for_{m}_tool'), []); [etiqueta('block', f'soberania:incorrect_for_{antes}_tool', S + ore) for antes in ordem[:max(0, i - 1)]]
    for forno, tempo in (('smelting', 400), ('blasting', 200)):
        receita(f'{lingote}_{forno}', {'type': f'minecraft:{forno}', 'category': 'misc', 'ingredient': [{'item': S + bruto}, {'item': S + ore}], 'result': {'id': S + lingote}, 'experience': 3 + 2 * i, 'cookingtime': tempo})
    receita(macico, {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['###'] * 3, 'key': {'#': {'tag': f'c:ingots/{m}'}}, 'result': {'id': S + macico, 'count': 1}})
    receita(f'{lingote}_do_bloco', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': S + macico}], 'result': {'id': S + lingote, 'count': 9}})
    antes = ordem[i - 1] if i else None
    for grupo, mao in ((FERRAMENTAS, True), (ARMADURA, False)):
        for peca, (np, ne, comum, tag) in grupo.items():
            nome = f'{peca}_de_{m}'; item(nome, f'{np} de {p}', f'{e} {ne}', mao); etiqueta('item', f'minecraft:{tag}', S + nome)
            receita(nome, {'type': 'minecraft:smithing_transform', 'template': {'item': S + decreto}, 'base': {'item': f'{S}{peca}_de_{antes}' if antes else f'minecraft:netherite_{comum}'}, 'addition': {'tag': f'c:ingots/{m}'}, 'result': {'id': S + nome, 'count': 1}})
etiqueta('block', 'soberania:incorrect_for_stiflerita_tool'); etiquetas[('block', 'soberania:incorrect_for_liga_da_coroa_tool')] = []
item('liga_da_coroa', 'Liga da Coroa', 'Crown Alloy'); item('cetro_da_coroa', 'Cetro da Coroa', 'Crown Scepter', True)
etiqueta('block', 'soberania:mineable/cetro_da_coroa', '#minecraft:mineable/pickaxe', '#minecraft:mineable/axe', '#minecraft:mineable/shovel', '#minecraft:mineable/hoe', '#minecraft:sword_efficient')
for t in ('swords', 'pickaxes', 'axes', 'shovels', 'hoes'): etiqueta('item', 'minecraft:' + t, S + 'cetro_da_coroa')
etiqueta('item', 'c:ingots', S + 'liga_da_coroa')
for (tipo, nome), valores in etiquetas.items():
    espaco, caminho = nome.split(':'); grava(f'data/{espaco}/tags/{tipo}/{caminho}.json', {'values': valores})
# Espaço de nomes só dos textos: assim ninguém disputa o pt_br.json do soberania.
grava('assets/soberania_niveis/lang/pt_br.json', pt); grava('assets/soberania_niveis/lang/en_us.json', en)
print(len(pt), 'nomes,', len(etiquetas), 'etiquetas')
