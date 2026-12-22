// Soberania: Ferro e Mana — scripts de servidor.
// Travas cruzadas do arco de progressão: receitas-chave de um pilar que
// exigem um componente de outro, para que os mods "conversem".
// Cada trava tem um comentário com o porquê. Era I: travas leves; nada do
// que a Era 0 pede fica mais difícil de obter.

ServerEvents.recipes(event => {
  // [Reino ← Ferro] A Torre de Guarda leva liga de andesito no lugar de duas
  // tábuas: o primeiro guarda da vila depende da primeira oficina.
  event.remove({ id: 'minecolonies:blockhutguardtower' })
  event.shaped(Item.of('minecolonies:blockhutguardtower', 2), ['XTX', 'ABA', 'XXX'], {
    X: '#minecraft:planks',
    T: 'structurize:sceptergold',
    B: 'minecraft:bow',
    A: 'create:andesite_alloy'
  }).id('soberania:trava/torre_de_guarda')

  // [Reino ← Mana] A Universidade troca um dos livros por uma gema de Source:
  // pesquisa começa com curiosidade pelo arcano.
  event.remove({ id: 'minecolonies:blockhutuniversity' })
  event.shaped('minecolonies:blockhutuniversity', ['XTX', 'XBX', 'XSX'], {
    X: '#minecraft:planks',
    T: 'structurize:sceptergold',
    B: 'minecraft:book',
    S: 'ars_nouveau:source_gem'
  }).id('soberania:trava/universidade')

  // [Ferro ← Tensura] A Prensa Mecânica leva um cristal mágico de baixa
  // qualidade: o primeiro braço do reino funciona a Magicules.
  event.remove({ id: 'create:crafting/kinetics/mechanical_press' })
  event.shaped('create:mechanical_press', ['S', 'C', 'I', 'M'], {
    S: 'create:shaft',
    C: 'create:andesite_casing',
    I: '#c:storage_blocks/iron',
    M: 'tensura:low_quality_magic_crystal'
  }).id('soberania:trava/prensa_mecanica')

  // [Mana ← Tensura] A Câmara de Imbuição leva cristais mágicos no lugar do
  // ouro: Source e Magicules são a mesma magia com nomes diferentes.
  event.remove({ id: 'ars_nouveau:imbuement_chamber' })
  event.shaped('ars_nouveau:imbuement_chamber', ['xyx', 'x x', 'xyx'], {
    x: 'ars_nouveau:archwood_planks',
    y: 'tensura:low_quality_magic_crystal'
  }).id('soberania:trava/camara_de_imbuicao')

  // Ponte (ADR-006): Selo de Vassalagem. Barato de propósito: o custo real do
  // vassalo foi a nomeação (Magicules); o selo é só a formalidade.
  event.shapeless('2x soberania:selo_de_vassalagem', [
    'minecraft:paper',
    'minecraft:gold_ingot',
    'tensura:low_quality_magic_crystal',
    'minecraft:ink_sac'
  ]).id('soberania:ponte/selo_de_vassalagem')
})

// ─── Travas v2 ───────────────────────────────────────────────────────────────
// Uma trava por entrada de camada, nunca em peça usada às dúzias. Sempre há duas rotas para os componentes:
//   colônia (barata, melhora com o nível do prédio) ou à mão (exige caçar monstros mais fortes).
// Cristais do Tensura caem pelo EP do monstro: baixo 1+, médio 3.000+, alto 9.000+.
ServerEvents.recipes(event => {
  const PECA = 'soberania:peca_de_mestre', SIGILO = 'soberania:sigilo_arcano', CORACAO = 'soberania:coracao_do_reino'
  const MEDIO = 'tensura:medium_quality_magic_crystal', ALTO = 'tensura:high_quality_magic_crystal'
  // Troca uma receita da bancada por outra: remove só a original, pelo id.
  const troca = (original, nome, saida, molde, chaves) => {
    event.remove({ id: original })
    event.shaped(saida, molde, chaves).id('soberania:trava/' + nome)
  }

  // Componentes, rota à mão (a da colônia é 2 a 4 vezes mais barata e não pede cristal)
  event.shaped(PECA, ['CAC', 'AMA', 'CAC'], { C: '#c:plates/iron', A: 'create:andesite_alloy', M: MEDIO }).id('soberania:componente/peca_de_mestre')
  event.shaped(SIGILO, ['ELE', 'PMP', 'ELE'], { E: 'irons_spellbooks:arcane_essence', L: 'minecraft:lapis_lazuli', P: 'minecraft:paper', M: MEDIO }).id('soberania:componente/sigilo_arcano')
  // O Coração junta tudo: a mão do ferreiro, a escrita do feiticeiro e um monstro de 9.000 EP.
  event.shaped(CORACAO, ['OPO', 'SMS', 'OPO'], { O: '#c:ingots/gold', P: PECA, S: SIGILO, M: ALTO }).id('soberania:componente/coracao_do_reino')

  // ── Ferro, meio ──
  // [← Reino] A Mão de Latão abre o Implantador e o latão automatizado: quem a molda é um mestre ferreiro.
  troca('create:crafting/kinetics/brass_hand', 'mao_de_latao', 'create:brass_hand', [' A ', 'BBB', ' B '], { A: PECA, B: '#c:plates/brass' })
  // [← Reino] O Infusor é a porta do Mekanism inteiro.
  troca('mekanism:metallurgic_infuser', 'infusor_metalurgico', 'mekanism:metallurgic_infuser', ['IFI', 'ROR', 'IPI'],
    { I: '#c:ingots/iron', F: 'minecraft:furnace', R: '#c:dusts/redstone', O: '#c:ingots/osmium', P: PECA })

  // ── Ferro, fim ── (um Coração para abrir cada uma)
  troca('ae2:network/blocks/controller', 'controlador_me', 'ae2:controller', ['SCS', 'FEF', 'SFS'],
    { S: 'ae2:smooth_sky_stone_block', F: 'ae2:fluix_crystal', E: 'ae2:engineering_processor', C: CORACAO })
  // Rede grande usa vários controladores: só o primeiro pede Coração, os outros saem dele pelo preço original (4 + 4 + 1 viram 3 + 4 + 1).
  event.shapeless('2x ae2:controller', ['ae2:controller', 'ae2:engineering_processor', '3x ae2:smooth_sky_stone_block', '4x ae2:fluix_crystal']).id('soberania:trava/controlador_me_extra')
  troca('mekanismgenerators:reactor/controller', 'controlador_de_fusao', 'mekanismgenerators:fusion_reactor_controller', ['CHC', 'FTF', 'FFF'],
    { C: '#c:circuits/ultimate', H: CORACAO, F: 'mekanismgenerators:fusion_reactor_frame', T: 'mekanism:basic_chemical_tank' })
  // Receita do tipo mek_data: guarda a energia e as melhorias dos itens usados, por isso não vira shaped comum.
  event.remove({ id: 'mekanism:digital_miner' })
  event.custom({
    type: 'mekanism:mek_data', category: 'misc', pattern: ['AHA', 'SRS', 'TXT'],
    key: {
      A: { tag: 'mekanism:alloys/atomic' }, H: { item: CORACAO }, S: { item: 'mekanism:logistical_sorter' },
      R: { item: 'mekanism:robit' }, T: { item: 'mekanism:teleportation_core' }, X: { item: 'mekanism:steel_casing' }
    },
    result: { count: 1, id: 'mekanism:digital_miner' }
  }).id('soberania:trava/minerador_digital')

  // ── Mana, começo ──
  // [← Ferro] Ouro prensado no lugar do lingote: a mesma quantidade de ouro, mas passa pela oficina.
  troca('ars_nouveau:enchanting_apparatus', 'aparato_de_encantamento', 'ars_nouveau:enchanting_apparatus', ['NSN', 'PDP', 'NSN'],
    { N: '#c:nuggets/gold', S: 'ars_nouveau:sourcestone', P: '#c:plates/gold', D: '#c:gems/diamond' })

  // ── Mana, meio ──
  // [← Reino] O feiticeiro escreve; o mago lê.
  event.remove({ id: 'ars_nouveau:apprentice_book_upgrade' })
  event.custom({
    type: 'ars_nouveau:book_upgrade', category: 'misc',
    ingredients: [
      { item: 'ars_nouveau:novice_spell_book' }, { tag: 'c:obsidians' }, { tag: 'c:gems/diamond' }, { tag: 'c:gems/diamond' }, { item: SIGILO },
      { item: 'minecraft:quartz_block' }, { item: 'minecraft:quartz_block' }, { tag: 'c:rods/blaze' }, { tag: 'c:rods/blaze' }
    ],
    result: { count: 1, id: 'ars_nouveau:apprentice_spell_book' }
  }).id('soberania:trava/livro_de_aprendiz')
  troca('irons_spellbooks:scroll_forge', 'forja_de_pergaminhos', 'irons_spellbooks:scroll_forge', ['DSD', ' O ', 'OOO'],
    { D: 'minecraft:polished_deepslate', S: SIGILO, O: 'minecraft:crying_obsidian' })
  troca('occultism:crafting/golden_sacrificial_bowl', 'tigela_sacrificial_dourada', 'occultism:golden_sacrificial_bowl', ['GSG', 'GBG', 'GGG'],
    { G: '#c:ingots/gold', S: SIGILO, B: 'occultism:sacrificial_bowl' })
  // [← Ferro] Uma bigorna, mesmo arcana, é serviço de ferreiro.
  troca('irons_spellbooks:arcane_anvil', 'bigorna_arcana', 'irons_spellbooks:arcane_anvil', ['APA', ' D ', 'SVS'],
    { A: 'minecraft:amethyst_block', P: PECA, D: '#c:gems/diamond', S: 'minecraft:polished_deepslate', V: 'minecraft:anvil' })

  // ── Mana, fim ──
  event.remove({ id: 'ars_nouveau:archmage_book_upgrade' })
  event.custom({
    type: 'ars_nouveau:book_upgrade', category: 'misc',
    ingredients: [
      { item: 'ars_nouveau:apprentice_spell_book' }, { tag: 'c:ender_pearls' }, { tag: 'c:ender_pearls' }, { item: CORACAO },
      { tag: 'c:gems/emerald' }, { tag: 'c:gems/emerald' }, { item: 'minecraft:totem_of_undying' }, { item: 'minecraft:nether_star' }, { item: 'ars_nouveau:wilden_tribute' }
    ],
    result: { count: 1, id: 'ars_nouveau:archmage_spell_book' }
  }).id('soberania:trava/livro_de_arquimago')

  // ── Reino ──
  // [← Tensura] O alquimista começa pela erva de cura de Tensura; o sítio místico, por um cristal de monstro.
  troca('minecolonies:blockhutalchemist', 'cabana_do_alquimista', 'minecolonies:blockhutalchemist', ['XTX', 'XBX', 'XHX'],
    { X: '#minecraft:planks', T: 'structurize:sceptergold', B: 'minecraft:brewing_stand', H: 'tensura:hipokute_grass' })
  troca('minecolonies:blockhutmysticalsite', 'sitio_mistico', 'minecolonies:blockhutmysticalsite', ['XTX', 'XMX', 'XXX'],
    { X: '#minecraft:planks', T: 'structurize:sceptergold', M: MEDIO })
  // [← Reino] A espada do salão é obra de mestre.
  troca('minecolonies:blockhutcombatacademy', 'academia_de_combate', 'minecolonies:blockhutcombatacademy', ['XTX', 'EPE', 'XXX'],
    { X: '#minecraft:planks', T: 'structurize:sceptergold', E: 'minecraft:iron_sword', P: PECA })
})

// A mesa de desmontagem do Twilight devolveria o cristal de uma Peça feita barata pelo Ferreiro (cristais infinitos),
// e o Coração de um controlador ME extra, que não gastou nenhum.
ServerEvents.tags('item', event => {
  event.add('twilightforest:banned_uncraftables', ['soberania:peca_de_mestre', 'soberania:sigilo_arcano', 'soberania:coracao_do_reino', 'ae2:controller'])
})

ServerEvents.loaded(event => {
  console.info('[soberania] scripts de servidor carregados')
})

// ─── Tomo dos guias ──────────────────────────────────────────────────────────
// Todos os manuais dos mods num livro só (Akashic Tome), para a mochila do recém-chegado não virar estante.
const tomoDosGuias = () => {
  let livros = ['ars_nouveau:worn_notebook', 'occultism:dictionary_of_spirits', 'astralsorcery:tome', 'mahoutsukai:guidebook', 'neovitae:guide_book', 'eternal_starlight:book',
    'immersiveengineering:manual', 'ae2:guide', 'modern_industrialization:guidebook', 'powah:book', 'actuallyadditions:booklet', 'draconicevolution:info_tablet',
    'rftoolsbase:manual', 'securitycraft:sc_manual', 'silentgear:guide_book', 'herbsandharvest:guide_book', 'cookingforblockheads:recipe_book', 'livingthings:lexicon']
    .filter(i => Item.exists(i)).map(i => `{id:"${i}",count:1}`)
  ;['irons_spellbooks:iss_guide_book', 'naturesaura:book', 'apotheosis:apoth_chronicle', 'mortal_cultivation:cultivation_guide', 'enderio:guide', 'pneumaticcraft:book',
    'industrialforegoing:industrial_foregoing', 'mysticalagriculture:guide', 'bigreactors:erguide', 'railcraft:guide_book', 'ad_astra:astrodux', 'productivebees:guide',
    'productivetrees:guide', 'productivemetalworks:guide', 'modularbees:modular_guide', 'modularrouters:book', 'laserio:laseriobook', 'advancedperipherals:manual',
    'justdirethings:justdirethingsbook', 'buildinggadgets2:buildinggadgets2book', 'mffs:handbook', 'sushigocrafting:sushigocrafting', 'merrymaking:merrymanual']
    .forEach(b => livros.push(`{id:"patchouli:guide_book",count:1,components:{"patchouli:book":"${b}"}}`))
  return Item.of(`akashictome:tome[akashictome:tool_content=[${livros.join(',')}]]`)
}

ServerEvents.recipes(event => {
  event.remove({ id: 'akashictome:tome' })
  event.shapeless(tomoDosGuias(), ['minecraft:book', '#c:bookshelves']).id('soberania:tomo_dos_guias')
})

// ─── Boas-vindas ─────────────────────────────────────────────────────────────
// Livro e Ampulheta uma vez por jogador em cada mundo (também em mundos antigos, na primeira entrada depois de atualizar).
PlayerEvents.loggedIn(event => {
  let player = event.player, dados = event.server.persistentData, chave = 'soberania_boas_vindas_' + player.uuid
  if (dados.getBoolean(chave)) return
  dados.putBoolean(chave, true)
  player.give('soberania:livro_da_soberania')
  player.give('soberania:ampulheta_do_renascimento')
  player.give(tomoDosGuias())
  // Este mod entrega o manual dele sem opção de desligar; já está no Tomo.
  event.server.scheduleInTicks(40, () => player.inventory.items.forEach(i => { if (String(i.toItemString()).indexOf('merrymaking:merrymanual') >= 0) i.count = 0 }))
  player.tell(Text.gold('Bem-vindo a Soberania! ').append(Text.white('Abra o ')).append(Text.lightPurple('Livro da Soberania')).append(Text.white(' que está na sua mochila: ele diz por onde começar.')))
})

// Perdeu o livro? Refaz barato. A Ampulheta não tem receita de propósito.
ServerEvents.recipes(event => {
  event.shapeless('soberania:livro_da_soberania', ['minecraft:book', 'minecraft:iron_ingot', 'tensura:low_quality_magic_crystal']).id('soberania:livro_da_soberania')
})
