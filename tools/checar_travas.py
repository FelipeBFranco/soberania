"""Analisa kubejs/travas_dump.json (gerado por tools/sonda_travas.js): o que cada trava passa a segurar e se há beco sem saída.
Uso: python -I tools/checar_travas.py <travas_dump.json>"""
import collections, json, re, sys
sys.stdout.reconfigure(encoding='utf-8'); R = json.load(open(sys.argv[1], encoding='utf-8'))['r']
MAQ = {'create:mixing': 'create:mechanical_mixer', 'create:pressing': 'create:mechanical_press', 'create:compacting': 'create:mechanical_press', 'create:deploying': 'create:deployer', 'create:sequenced_assembly': 'create:deployer',
       'create:mechanical_crafting': 'create:mechanical_crafter', 'create:crushing': 'create:crushing_wheel', 'create:milling': 'create:millstone', 'create:splashing': 'create:encased_fan', 'create:haunting': 'create:encased_fan',
       'mekanism:metallurgic_infusing': 'mekanism:metallurgic_infuser', 'mekanism:enriching': 'mekanism:enrichment_chamber', 'mekanism:crushing': 'mekanism:crusher', 'mekanism:compressing': 'mekanism:osmium_compressor',
       'ars_nouveau:enchanting_apparatus': 'ars_nouveau:enchanting_apparatus', 'ars_nouveau:imbuement': 'ars_nouveau:imbuement_chamber', 'occultism:ritual': 'occultism:golden_sacrificial_bowl', 'ae2:inscriber': 'ae2:inscriber'}
SOLTOS = re.compile(r'^minecraft:|^tensura:(low|medium|high)_quality_magic_crystal$|^irons_spellbooks:(arcane_essence|hogskin)$|raw_|_ore$|^ars_nouveau:.*archwood|^ae2:(sky_stone_block|certus_quartz_crystal|charged_certus_quartz_crystal|fluix_crystal)$|^occultism:(otherstone|sacrificial_bowl)|^ae2:.*_press$|^biomeswevegone:')
feitos = {r[2] for r in R}; todos = {i for r in R for l in r[3] for i in l} | feitos
base = {i for i in todos if i not in feitos or SOLTOS.search(i)}
def alcanca(sem=()):
    ok = base - set(sem); resta = [r for r in R if r[2] not in sem]; mudou = True
    while mudou:
        mudou = False; fica = []
        for r in resta:
            m = MAQ.get(r[1])
            if (not m or m in ok) and all(any(i in ok for i in l) for l in r[3]):
                if r[2] not in ok: ok.add(r[2]); mudou = True
            else: fica.append(r)
        resta = fica
    return ok
cheio = alcanca()
COMP = ['soberania:peca_de_mestre', 'soberania:sigilo_arcano', 'soberania:coracao_do_reino']
travas = sorted({r[2] for r in R if r[0].startswith(('soberania:trava/', 'soberania:componente/'))})
print('receitas', len(R), '| itens fabricáveis', len(cheio)); print('BECOS (não dá para fabricar à mão):', [t for t in travas if t not in cheio] or 'nenhum')
print('componentes sem depender de nenhuma trava v2:', {c: c in alcanca([t for t in travas if t not in COMP and t not in ('create:mechanical_press', 'ars_nouveau:imbuement_chamber', 'minecolonies:blockhutguardtower', 'minecolonies:blockhutuniversity')]) for c in COMP})
quests = set(sys.argv[2].split(',')) if len(sys.argv) > 2 else set()
for t in COMP + [t for t in travas if t not in COMP]:
    p = cheio - alcanca([t]) - {t}; c = collections.Counter(i.split(':')[0] for i in p); proprio = t.split(':')[0]
    print(f'\n{t}: segura {len(p)} itens {dict(c.most_common(9))}'); fora = sorted(i for i in p if i.split(':')[0] != proprio)
    if t not in COMP and fora: print('   de outros mods:', ', '.join(fora[:24]), '…' if len(fora) > 24 else '')
    if p & quests: print('   PEDIDOS NAS MISSÕES:', sorted(p & quests))
