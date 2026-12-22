// Soberania: Ferro e Mana. Ligações das máquinas e magias novas com a colônia e com o Tensura.
// Regra: só a entrada de cada mod pede componente, nunca peça usada às dúzias. Peça de Mestre = Ferreiro,
// Sigilo Arcano = Feiticeiro, Coração do Reino = o que dá recurso sem fim. Todos têm rota à mão em soberania.js.

ServerEvents.recipes(event => {
  const P = 'soberania:peca_de_mestre', S = 'soberania:sigilo_arcano', C = 'soberania:coracao_do_reino'
  const BAIXO = 'tensura:low_quality_magic_crystal', MEDIO = 'tensura:medium_quality_magic_crystal'
  // '#x' é tag, 'x' é item, objeto passa direto (ingredientes próprios de cada mod).
  const ing = x => typeof x !== 'string' ? x : x[0] == '#' ? { tag: x.substring(1) } : { item: x }
  const troca = (original, nome, saida, qtd, molde, chaves, tipo) => {
    let key = {}
    Object.keys(chaves).forEach(k => { key[k] = ing(chaves[k]) })
    event.remove({ id: original })
    let r = { type: tipo || 'minecraft:crafting_shaped', category: 'misc', pattern: molde, key: key, result: { count: qtd, id: saida } }
    if (tipo == 'create:mechanical_crafting') r.accept_mirrored = true
    event.custom(r).id('soberania:trava/' + nome)
  }

  // ── Ferro, já no pack ──
  troca('create:crafting/schematics/schematicannon', 'canhao_de_esquemas', 'create:schematicannon', 1, [' I ', 'LIL', 'SPS'],
    { I: 'minecraft:iron_block', L: '#minecraft:logs', S: 'minecraft:smooth_stone', P: P })
  troca('functionalstorage:storage_controller', 'controlador_de_gavetas', 'functionalstorage:storage_controller', 1, ['IBI', 'CPC', 'IBI'],
    { I: '#c:stones', B: 'minecraft:quartz_block', P: P, C: { type: 'functionalstorage:tag_without_component', tag: 'functionalstorage:drawer' } })
  troca('immersiveengineering:crafting/workbench', 'bancada_do_engenheiro', 'immersiveengineering:workbench', 1, ['Pss', 'c f'],
    { P: P, s: '#immersiveengineering:treated_wood_slab', c: 'immersiveengineering:craftingtable', f: 'immersiveengineering:treated_fence' })
  troca('toms_storage:crafting_terminal', 'terminal_de_criacao', 'toms_storage:crafting_terminal', 1, ['cSc', 'dtd', 'cdc'],
    { c: 'minecraft:crafting_table', d: '#c:gems/diamond', t: 'toms_storage:storage_terminal', S: S })
  troca('mekanism:teleporter', 'teleportador', 'mekanism:teleporter', 1, ['CSC', 'XTX', 'CXC'],
    { C: '#c:circuits/basic', X: 'mekanism:steel_casing', T: 'mekanism:teleportation_core', S: S })

  // ── Máquinas novas ──
  troca('enderio:alloy_smelter', 'fundidora_de_ligas', 'enderio:alloy_smelter', 1, ['GPG', 'FVF', 'IOI'],
    { G: '#c:gears/iron', P: P, F: 'minecraft:furnace', V: 'enderio:void_chassis', I: '#c:ingots/iron', O: '#c:obsidians' })
  troca('industrialforegoing:dissolution_chamber', 'camara_de_dissolucao', 'industrialforegoing:dissolution_chamber', 1, ['PCP', 'BMB', 'KDG'],
    { P: '#c:plastics', C: '#c:chests/wooden', B: 'minecraft:bucket', M: '#industrialforegoing:machine_frame/pity', K: P, D: '#c:gears/diamond', G: '#c:ingots/gold' })
  // Sai de 16 em 16: uma Peça resolve muitas câmaras.
  troca('pneumaticcraft:pressure_chamber_valve', 'valvula_de_pressao', 'pneumaticcraft:pressure_chamber_valve', 16, ['IPI', 'ITI', 'III'],
    { I: '#c:ingots/compressed_iron', P: P, T: 'pneumaticcraft:pressure_tube' })
  troca('actuallyadditions:atomic_reconstructor', 'reconstrutor_atomico', 'actuallyadditions:atomic_reconstructor', 1, ['IMI', 'RCR', 'IRI'],
    { I: '#c:ingots/iron', M: MEDIO, R: '#c:dusts/redstone', C: 'actuallyadditions:iron_casing' })
  troca('justdirethings:generatort1', 'gerador_direto', 'justdirethings:generatort1', 1, ['iri', 'MfM', 'iri'],
    { i: 'justdirethings:ferricore_ingot', r: 'minecraft:redstone', M: BAIXO, f: 'minecraft:blast_furnace' })
  troca('oritech:crafting/pulverizer', 'pulverizador', 'oritech:pulverizer_block', 1, ['fef', 'fcf', 'sbs'],
    { f: 'minecraft:iron_ingot', e: '#c:plates/iron', c: '#c:ingots/nickel', s: 'oritech:motor', b: '#c:storage_blocks/copper' })
  troca('createaddition:mechanical_crafting/alternator', 'alternador', 'createaddition:alternator', 1, ['  A  ', ' ISI ', 'ISRSI', ' ISI ', '  M  '],
    { A: 'create:andesite_alloy', I: '#c:plates/iron', S: 'createaddition:copper_spool', R: '#c:rods/iron', M: MEDIO }, 'create:mechanical_crafting')
  // Foguete é obra de reino: a bancada espacial pede o mestre ferreiro.
  troca('ad_astra:nasa_workbench', 'bancada_espacial', 'ad_astra:nasa_workbench', 1, ['|P|', 'TCT', '#B#'],
    { '|': '#ad_astra:iron_rods', P: P, T: 'minecraft:redstone_torch', C: 'minecraft:crafting_table', '#': '#ad_astra:steel_plates', B: '#ad_astra:steel_blocks' })
  ;['uranium', 'yellorium'].forEach(m => {
    troca('bigreactors:reactor/basic/controller_ingots_' + m, 'reator_basico_' + m, 'bigreactors:basic_reactorcontroller', 1, ['CPC', 'YDY', 'CRC'],
      { C: 'bigreactors:basic_reactorcasing', P: P, Y: '#c:ingots/' + m, D: '#c:gems/diamond', R: '#c:dusts/redstone' })
    troca('bigreactors:reactor/reinforced/controller_ingots_' + m, 'reator_reforcado_' + m, 'bigreactors:reinforced_reactorcontroller', 1, ['CHC', 'YDY', 'CRC'],
      { C: 'bigreactors:reinforced_reactorcasing', H: C, Y: '#c:ingots/' + m, D: '#c:storage_blocks/diamond', R: '#c:dusts/redstone' })
  })

  // Rotas alternativas que pulariam a Peça.
  ;['oritech:crafting/pulverizeralt', 'pneumaticcraft:pressure_chamber_valve_x1', 'pneumaticcraft:pressure_chamber_valve_x4'].forEach(i => event.remove({ id: i }))

  // ── Fim: armazém digital, fusão de Draconic e recurso sem fim ── (um Coração cada)
  troca('refinedstorage:controller', 'controlador_refinado', 'refinedstorage:controller', 1, ['EPE', 'SMS', 'ECE'],
    { E: 'refinedstorage:quartz_enriched_iron', P: 'refinedstorage:advanced_processor', S: '#c:silicon', M: 'refinedstorage:machine_casing', C: C })
  troca('draconicevolution:machines/crafting_core', 'nucleo_de_fusao_draconico', 'draconicevolution:crafting_core', 1, ['AHA', 'BCB', 'ABA'],
    { A: '#c:storage_blocks/lapis', H: C, B: '#c:gems/diamond', C: 'draconicevolution:draconium_core' })
  troca('mysticalagriculture:infusion_altar', 'altar_de_infusao', 'mysticalagriculture:infusion_altar', 1, ['GWG', ' C ', 'SSS'],
    { G: '#c:ingots/gold', W: 'minecraft:red_wool', C: C, S: 'minecraft:stone' })
  troca('hostilenetworks:sim_chamber', 'camara_de_simulacao', 'hostilenetworks:sim_chamber', 1, [' G ', 'ECE', 'MRM'],
    { G: '#c:glass_panes', E: 'minecraft:ender_pearl', C: C, M: '#c:gems/lapis', R: 'minecraft:comparator' })
  event.shapeless('2x hostilenetworks:sim_chamber', ['hostilenetworks:sim_chamber', '#c:glass_panes', '2x minecraft:ender_pearl', '#c:obsidians', '2x #c:gems/lapis', 'minecraft:comparator'])
    .id('soberania:trava/camara_de_simulacao_extra')
  troca('quarryplus:quarry', 'escavadeira', 'quarryplus:quarry', 1, ['ioi', 'gCg', 'iRm'],
    { i: '#c:ingots/iron', o: '#c:obsidians', g: 'minecraft:diamond_pickaxe', C: C, R: '#c:storage_blocks/redstone', m: '#quarryplus:markers' })
  troca('industrialforegoing:ore_laser_base', 'base_do_laser_de_minerio', 'industrialforegoing:ore_laser_base', 1, ['pCp', 'bmb', 'grg'],
    { p: '#c:plastics', C: C, b: '#c:ores/iron', m: '#industrialforegoing:machine_frame/advanced', g: '#c:gears/diamond', r: '#c:dusts/redstone' })
  troca('industrialforegoing:mob_duplicator', 'duplicador_de_criaturas', 'industrialforegoing:mob_duplicator', 1, ['PWP', 'CMC', 'EHE'],
    { P: '#c:plastics', W: 'minecraft:nether_wart', C: 'minecraft:magma_cream', M: '#industrialforegoing:machine_frame/advanced', E: 'minecraft:emerald', H: C })

  // Copiar qualquer item (até um Coração) tira o sentido do reino: as máquinas de replicar ficam sem receita.
  ;['mekmm:replicator', 'mekmm:fluid_replicator', 'mekmm:chemical_replicator', 'modern_industrialization:replicator', 'quarryplus:adv_quarry']
    .forEach(i => event.remove({ output: i }))

  // ── Magia ──
  troca('hexerei:mixing_cauldron', 'caldeirao_de_mistura', 'hexerei:mixing_cauldron', 1, ['T T', '#C#', '#M#'],
    { T: 'minecraft:torch', '#': 'minecraft:iron_ingot', C: 'minecraft:cauldron', M: BAIXO })
  event.remove({ id: 'hexerei:willow_broom_from_mixing_cauldron' })
  event.custom({
    type: 'hexerei:mixingcauldron', fluid: { id: 'minecraft:water', amount: 1000 },
    ingredients: ['hexerei:blood_bottle', 'hexerei:willow_log', 'minecraft:gold_block', 'minecraft:wheat', 'hexerei:mandrake_root', S, 'minecraft:gold_block', 'hexerei:willow_log'].map(i => ({ item: i })),
    output: { id: 'hexerei:willow_broom' }
  }).id('soberania:trava/vassoura_de_salgueiro')
  troca('irons_spellbooks:inscription_table', 'mesa_de_inscricao', 'irons_spellbooks:inscription_table', 1, ['M B', 'TTT', 'L L'],
    { M: BAIXO, B: 'minecraft:book', T: '#minecraft:wooden_slabs', L: '#minecraft:wooden_fences' })
  troca('irons_spellbooks:alchemist_cauldron', 'caldeirao_do_alquimista', 'irons_spellbooks:alchemist_cauldron', 1, ['IHI', 'ICI', 'EFE'],
    { I: '#c:ingots/iron', H: 'tensura:hipokute_grass', C: 'minecraft:cauldron', E: 'irons_spellbooks:arcane_essence', F: 'irons_spellbooks:cinder_essence' })
  event.remove({ id: 'occultism:ritual/craft_storage_controller_base' })
  event.custom({
    type: 'occultism:ritual', activation_item: { item: 'occultism:book_of_binding_bound_foliot' }, duration: 60,
    ingredients: [{ item: 'occultism:otherstone_pedestal' }, { tag: 'c:ingots/copper' }, { item: S }, { tag: 'c:ingots/gold' }],
    pentacle_id: 'occultism:craft_foliot', result: { count: 1, id: 'occultism:storage_controller_base' },
    ritual_dummy: { count: 1, id: 'occultism:ritual_dummy/craft_storage_controller_base' }, ritual_type: 'occultism:craft'
  }).id('soberania:trava/base_do_armazem_dimensional')
  troca('waystones:warp_plate', 'placa_de_teleporte', 'waystones:warp_plate', 1, ['SGS', 'WFW', 'SWS'],
    { S: 'minecraft:stone_bricks', G: S, W: 'waystones:warp_dust', F: 'waystones:dormant_shard' })
  event.shapeless('2x waystones:warp_plate', ['waystones:warp_plate', 'waystones:dormant_shard', '4x waystones:warp_dust', '3x minecraft:stone_bricks']).id('soberania:trava/placa_de_teleporte_extra')
  troca('twilightforest:uncrafting_table', 'mesa_de_desmontagem', 'twilightforest:uncrafting_table', 1, ['###', '#X#', '#P#'],
    { '#': 'minecraft:crafting_table', X: 'twilightforest:maze_map_focus', P: P })
  troca('evilcraft:crafting/blood_infuser', 'infusor_de_sangue', 'evilcraft:blood_infuser', 1, ['CSC', 'CIC', 'CCC'],
    { C: '#c:cobblestones', S: S, I: 'evilcraft:blood_infusion_core' })
  troca('powah:crafting/energizing_orb', 'orbe_energizante', 'powah:energizing_orb', 1, ['gSg', 'gcg', 'rrr'],
    { g: '#c:glass_blocks', S: S, c: 'powah:dielectric_casing', r: 'powah:dielectric_rod_horizontal' })

  // ── Tensura ──
  troca('tensura:spellbinding_table', 'mesa_de_vinculo', 'tensura:spellbinding_table', 1, [' N ', 'S#S', '#G#'],
    { N: 'tensura:magic_stone', S: 'tensura:silver_ingot', '#': 'minecraft:crying_obsidian', G: S })
  troca('tensura:kiln', 'forno_de_fusao', 'tensura:kiln', 1, ['#N#', 'CBC', '#P#'],
    { '#': 'minecraft:obsidian', N: 'minecraft:netherite_ingot', C: 'minecraft:cauldron', B: 'minecraft:blast_furnace', P: P })
  troca('tensura:warp_core', 'nucleo_de_dobra', 'tensura:warp_core', 1, ['ELC', 'LSL', 'CLE'],
    { E: 'minecraft:ender_pearl', L: 'tensura:low_magisteel_ingot', C: 'tensura:element_core_space', S: 'waystones:warp_stone' })
  event.remove({ id: 'tensura:smithing/warp_core' })
  event.custom({
    type: 'tensura:smithing_bench', input1: { item: 'waystones:warp_stone' }, input2: { item: 'tensura:low_magisteel_ingot' }, input3: { item: 'tensura:element_core_space' }, input4: { item: 'minecraft:ender_pearl' },
    inputAmount2: 4, inputAmount3: 2, inputAmount4: 2, output: { count: 1, id: 'tensura:warp_core' }, schematics: ['tensura:low_magisteel_gear_schematic']
  }).id('soberania:trava/nucleo_de_dobra_na_forja')

  // ── Reino ── (prédios que passam pela oficina)
  const planta = { X: '#minecraft:planks', T: 'structurize:sceptergold' }
  const predio = (id, nome, molde, extra) => troca('minecolonies:' + id, nome, 'minecolonies:' + id, 1, molde, Object.assign({}, planta, extra))
  predio('blockhutblacksmith', 'ferreiro', ['XTX', 'BAB', 'XXX'], { B: 'minecraft:iron_ingot', A: 'create:andesite_alloy' })
  predio('blockhutmechanic', 'mecanico', ['XTX', 'EBX', 'XXX'], { B: 'minecraft:redstone_block', E: 'create:cogwheel' })
  predio('blockhutwarehouse', 'armazem', ['XTX', 'XBX', 'XXX'], { B: { type: 'functionalstorage:tag_without_component', tag: 'functionalstorage:drawer' } })
  predio('blockhutbarracks', 'quartel', ['XTX', 'XBX', 'XPX'], { B: 'minecraft:iron_block', P: P })
})

// Quem levou componente não volta a ser componente na mesa de desmontagem, nem as cópias que saíram sem pagar um.
ServerEvents.tags('item', event => {
  event.add('twilightforest:banned_uncraftables', [
    'create:schematicannon', 'functionalstorage:storage_controller', 'immersiveengineering:workbench', 'toms_storage:crafting_terminal', 'mekanism:teleporter',
    'enderio:alloy_smelter', 'industrialforegoing:dissolution_chamber', 'pneumaticcraft:pressure_chamber_valve', 'actuallyadditions:atomic_reconstructor',
    'justdirethings:generatort1', 'ad_astra:nasa_workbench', 'bigreactors:basic_reactorcontroller', 'bigreactors:reinforced_reactorcontroller', 'refinedstorage:controller',
    'draconicevolution:crafting_core', 'mysticalagriculture:infusion_altar', 'hostilenetworks:sim_chamber', 'quarryplus:quarry', 'industrialforegoing:ore_laser_base',
    'industrialforegoing:mob_duplicator', 'waystones:warp_plate', 'twilightforest:uncrafting_table', 'evilcraft:blood_infuser', 'powah:energizing_orb',
    'tensura:spellbinding_table', 'tensura:kiln', 'minecolonies:blockhutbarracks'
  ])
})

// Monstro de Tensura dá alma e EP; chefe dá troféu único. Spawner, clone e simulação desses viraria poder de graça.
// Gente da colônia não cabe em frasco nenhum; invasor criado sem colônia derruba o mundo.
ServerEvents.tags('entity_type', event => {
  const semCopia = [/^(tensura|mysticism|trarcane|stextras|tensura_kumodesu|tensura_neb|tensuramoreskills|tennogamenolife|mortal_cultivation):.*/, /^(cataclysm|mowziesmobs|minecolonies):.*/, '#c:bosses']
  ;['apothic_spawners:blacklisted_from_spawners', 'enderio:spawner_blacklist', 'industrialforegoing:mob_duplicator_blacklist', 'oritech:spawner_blacklist',
    'ars_additions:source_spawner_denylist', 'justdirethings:paradox_deny'].forEach(t => semCopia.forEach(m => event.add(t, m)))
  ;['c:capturing_not_supported', 'enderio:soul_vial_blacklist', 'occultism:soul_gem_deny_list', 'occultism:fragile_soul_gem_deny_list', 'industrialforegoing:mob_imprisonment_tool_blacklist',
    'justdirethings:creature_catcher_deny', 'ars_nouveau:jar_blacklist'].forEach(t => event.add(t, /^minecolonies:.*/))
})
