// Soberania: Ferro e Mana — scripts de inicialização (registro de itens/blocos).

StartupEvents.registry('item', event => {
  // Ponte Tensura ↔ MineColonies (ADR-006): usado num súdito nomeado dentro da
  // própria colônia, faz ele jurar vassalagem e ir morar na Taverna.
  event.create('soberania:selo_de_vassalagem')
    .texture('minecraft:item/name_tag')
    .glow(true)
    .maxStackSize(16)
    .rarity('uncommon')

  // Componentes das travas v2: abrem as camadas do meio e do fim de Ferro e Mana.
  // Os dois primeiros são feitos pelos artesãos da colônia (soberania-data/.../crafterrecipes),
  // com uma rota à mão mais cara. Texturas: arte/gerar_itens.py.
  event.create('soberania:peca_de_mestre').maxStackSize(64).rarity('uncommon')
  event.create('soberania:sigilo_arcano').maxStackSize(64).rarity('uncommon')
  event.create('soberania:coracao_do_reino').maxStackSize(16).rarity('epic').glow(true).fireResistant(true)
})
