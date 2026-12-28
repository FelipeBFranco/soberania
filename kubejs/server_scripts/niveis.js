// Soberania: Ferro e Mana. Os três metais do reino e as fornalhas em níveis.
// Cada nível passa por tecnologia (T), magia (G) e reino (Coração, Peça de Mestre e Sigilo Arcano). Quantidades e peças se trocam aqui.
// As fornalhas são do Iron Furnaces: carvão por padrão; com a melhoria Fábrica, energia; com a Gerador, produzem energia. Velocidade em config/ironfurnaces-common.toml.
ServerEvents.recipes(event => {
  const P = 'soberania:peca_de_mestre', S = 'soberania:sigilo_arcano', C = 'soberania:coracao_do_reino', LIGA = 'soberania:liga_da_coroa'
  const NIVEIS = [
    { metal: 'stiflerita', forno: 'allthemodium', antes: 'netherite', placa: 'minecraft:netherite_ingot', T: 'mekanism:alloy_atomic', G: 'irons_spellbooks:arcane_ingot', centro: C, base: 'mekanism:steel_casing' },
    { metal: 'velarita', forno: 'vibranium', antes: 'allthemodium', placa: '#c:ingots/stiflerita', T: 'mekanism:ultimate_control_circuit', G: 'occultism:iesnium_ingot', centro: C, base: 'mekanism:ultimate_control_circuit' },
    { metal: 'soberanio', forno: 'unobtainium', antes: 'vibranium', placa: '#c:ingots/velarita', T: 'draconicevolution:awakened_core', G: 'tensura:hihiirokane_ingot', centro: C, base: LIGA }
  ]
  NIVEIS.forEach((n, i) => {
    const M = '#c:ingots/' + n.metal
    // O decreto é o molde da forja. O segundo e o terceiro pedem o metal de antes: ninguém pula um nível.
    event.shaped('2x soberania:decreto_de_' + n.metal, ['PTS', 'MCM', 'AGA'], { P: P, T: n.T, S: S, M: M, C: n.centro, G: n.G, A: i == 0 ? 'minecraft:netherite_ingot' : n.placa }).id('soberania:niveis/decreto_de_' + n.metal)
    ;['furnaces/' + n.forno + '_furnace', 'upgrades/upgrade_' + n.forno].forEach(r => event.remove({ id: 'ironfurnaces:' + r }))
    const chaves = { M: M, C: C, P: P, S: S, T: n.base }
    event.shaped('ironfurnaces:' + n.forno + '_furnace', ['MCM', 'PFS', 'MTM'], Object.assign({ F: '#c:furnaces/' + n.antes }, chaves)).id('soberania:niveis/fornalha_de_' + n.metal)
    event.shaped('ironfurnaces:upgrade_' + n.forno, ['MCM', 'PFS', 'MTM'], Object.assign({ F: n.placa }, chaves)).id('soberania:niveis/melhoria_de_' + n.metal)
    // Duas vezes mais metal para quem passa o minério pela máquina.
    event.custom({ type: 'mekanism:enriching', input: { count: 1, tag: 'c:ores/' + n.metal }, output: { count: 2, id: 'soberania:' + n.metal + (n.metal == 'soberanio' ? '_bruto' : '_bruta') } }).id('soberania:niveis/enriquecer_' + n.metal)
  })
  // Liga da Coroa: os três metais e um Coração.
  event.shapeless('2x ' + LIGA, ['2x #c:ingots/stiflerita', '2x #c:ingots/velarita', '2x #c:ingots/soberanio', C]).id('soberania:niveis/liga_da_coroa')
  // Cetro da Coroa: o ferro monta, a mana segura, o reino assiste. As cinco ferramentas de Soberânio viram uma.
  const it = id => ({ item: id })
  event.custom({
    type: 'create:mechanical_crafting', category: 'misc', accept_mirrored: false, show_notification: true,
    pattern: [' LCL ', 'LEXAL', ' HDP ', '  B  ', '  L  '],
    key: { L: it(LIGA), C: it(C), E: it('soberania:espada_de_soberanio'), X: it('soberania:picareta_de_soberanio'), A: it('soberania:machado_de_soberanio'), H: it('soberania:enxada_de_soberanio'), P: it('soberania:pa_de_soberanio'), D: it('soberania:decreto_de_soberanio'), B: it('soberania:bloco_de_soberanio') },
    result: { count: 1, id: 'soberania:cetro_da_coroa' }
  }).id('soberania:niveis/cetro_da_coroa')
})

// Quem levou Coração não volta a ser Coração na mesa de desmontagem.
ServerEvents.tags('item', event => {
  event.add('twilightforest:banned_uncraftables', ['soberania:liga_da_coroa', 'soberania:cetro_da_coroa'])
  ;['stiflerita', 'velarita', 'soberanio'].forEach(m => event.add('twilightforest:banned_uncraftables', ['soberania:decreto_de_' + m, 'soberania:paxel_de_' + m]))
  ;['allthemodium', 'vibranium', 'unobtainium'].forEach(f => event.add('twilightforest:banned_uncraftables', ['ironfurnaces:' + f + '_furnace', 'ironfurnaces:upgrade_' + f]))
})
