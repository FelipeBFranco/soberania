// Soberania: Ferro e Mana. A Coroa de Ferro e Mana, objetivo final do pack.
// As Regalias só saem do capítulo A Coroa (tools/quests/a_coroa.toml), três de cada família; a receita não sabe o que cada uma pediu,
// então trocar uma prova mexe só na quest. A montagem é na grade do Create: o ferro monta, a mana segura, o reino assiste.
ServerEvents.recipes(event => {
  event.custom({
    type: 'create:mechanical_crafting',
    category: 'misc',
    accept_mirrored: false,
    pattern: [
      'R F M',
      'RWFWM',
      'RPFPM',
      'OOCOO',
      'OOWOO'
    ],
    key: {
      R: { item: 'soberania:regalia_do_reino' },
      F: { item: 'soberania:regalia_de_ferro' },
      M: { item: 'soberania:regalia_de_mana' },
      W: { item: 'soberania:regalia_dos_mundos' },
      P: { item: 'tensura:pure_magisteel_ingot' },
      C: { item: 'soberania:coracao_do_reino' },
      O: { tag: 'c:storage_blocks/gold' }
    },
    result: { count: 1, id: 'soberania:coroa_de_ferro_e_mana' }
  }).id('soberania:coroa/coroa_de_ferro_e_mana')
})

// A Coroa não volta a ser Regalia na mesa de desmontagem.
ServerEvents.tags('item', event => {
  event.add('twilightforest:banned_uncraftables', [
    'soberania:regalia_do_reino', 'soberania:regalia_de_ferro', 'soberania:regalia_de_mana', 'soberania:regalia_dos_mundos', 'soberania:coroa_de_ferro_e_mana'
  ])
})
