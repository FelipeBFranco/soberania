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

  // Objetivo final (capítulo A Coroa): 12 Regalias, só como prêmio de quest, viram a Coroa. Receita em server_scripts/coroa.js.
  ;['do_reino', 'de_ferro', 'de_mana', 'dos_mundos'].forEach(f => event.create('soberania:regalia_' + f).maxStackSize(16).rarity('rare').fireResistant(true))
  event.create('soberania:coroa_de_ferro_e_mana').maxStackSize(1).rarity('epic').glow(true).fireResistant(true)

  // Livro do pack (conteúdo em tools/gerar_livro.py): abre a tela do Modonomicon.
  event.create('soberania:livro_da_soberania').maxStackSize(1).rarity('rare').fireResistant(true)
    .use((level, player, hand) => {
      if (level.isClientSide()) global.semDerrubar(() => global.abrirLivroDaSoberania())
      return true
    })

  // Dois renascimentos além do primeiro. O dano só mostra a areia; a conta que vale é por jogador, no servidor.
  event.create('soberania:ampulheta_do_renascimento').maxDamage(2).disableRepair().rarity('epic').fireResistant(true)
    .useAnimation('bow')
    .useDuration((stack, entity) => 60)
    .use((level, player, hand) => true)
    .finishUsing((stack, level, entity) => {
      if (!level.isClientSide() && entity.isPlayer()) global.semDerrubar(() => global.virarAmpulheta(stack, level, entity))
      return stack
    })
})

// Os metais do reino, do soberania_bridge (tools/gerar_niveis.py), e as fornalhas que eles abrem.
global.metaisDoReino = [['stiflerita', 'bruta', 'allthemodium'], ['velarita', 'bruta', 'vibranium'], ['soberanio', 'bruto', 'unobtainium']].reduce((tudo, m) => tudo.concat(
  ['minerio_de_' + m[0], m[0] + '_' + m[1], 'lingote_de_' + m[0], 'bloco_de_' + m[0], 'decreto_de_' + m[0]].concat(['espada', 'picareta', 'machado', 'pa', 'enxada', 'paxel', 'elmo', 'peitoral', 'calca', 'botas'].map(p => p + '_de_' + m[0])).map(i => 'soberania:' + i),
  ['ironfurnaces:' + m[2] + '_furnace', 'ironfurnaces:upgrade_' + m[2]]), []).concat(['soberania:liga_da_coroa', 'soberania:cetro_da_coroa'])

// Aba própria no criativo, na ordem em que os itens aparecem numa partida.
StartupEvents.registry('creative_mode_tab', event => {
  event.create('soberania:itens').displayName(Text.of('Soberania')).icon(() => 'soberania:coracao_do_reino').content(() => [
    'soberania:livro_da_soberania', 'soberania:ampulheta_do_renascimento', 'soberania:selo_de_vassalagem',
    'soberania:peca_de_mestre', 'soberania:sigilo_arcano', 'soberania:coracao_do_reino',
    'soberania:regalia_do_reino', 'soberania:regalia_de_ferro', 'soberania:regalia_de_mana', 'soberania:regalia_dos_mundos', 'soberania:coroa_de_ferro_e_mana'
  ].concat(global.metaisDoReino))
})
StartupEvents.modifyCreativeTab('kubejs:tab', event => event.remove('@soberania'))

// Erro dentro do uso de um item fecha o jogo; aqui ele só vai para o log.
global.semDerrubar = acao => { try { acao() } catch (e) { console.error('Soberania: ' + e) } }

global.abrirLivroDaSoberania = () => {
  const Telas = Java.loadClass('com.klikli_dev.modonomicon.client.gui.BookGuiManager')
  const Endereco = Java.loadClass('com.klikli_dev.modonomicon.client.gui.book.BookAddress')
  const Livros = Java.loadClass('com.klikli_dev.modonomicon.data.BookDataManager')
  let livro = Livros.get().getBook('soberania:livro')
  // Assinatura explícita: há dois defaultFor e o Rhino derruba o jogo se tiver que escolher.
  if (livro) Telas.get().openBook(Endereco['defaultFor(com.klikli_dev.modonomicon.book.Book)'](livro))
}

// O Tensura recusa renascer no mundo espiritual e em biomas hostis; aqui vale a mesma regra.
global.renascerSeguro = (level, pos) => {
  const Chave = Java.loadClass('net.minecraft.resources.ResourceKey')
  const Registros = Java.loadClass('net.minecraft.core.registries.Registries')
  const Habilidades = Java.loadClass('io.github.manasmods.tensura.ability.SkillUtils')
  const Biomas = Java.loadClass('io.github.manasmods.tensura.data.TensuraBiomeTags')
  if (Habilidades.inSpiritualWorld(Chave.create(Registros.DIMENSION, String(level.dimension)))) return false
  return !level.getBiome(pos).tags().anyMatch(t => t.equals(Biomas.IS_UNSAFE_FOR_SPAWN))
}

// Zera o personagem do Tensura como o Pergaminho de Reinício de Personagem, sem a multa do contador de reinícios.
global.virarAmpulheta = (stack, level, player) => {
  const Pergaminho = Java.loadClass('io.github.manasmods.tensura.item.misc.ResetScrollItem')
  const Racas = Java.loadClass('io.github.manasmods.manascore.race.api.RaceAPI')
  let contas = level.server.persistentData, chave = 'soberania_renasceu_' + player.uuid, usadas = contas.getInt(chave)
  let avisa = (cor, texto) => player.tell(Text.of(texto).color(cor))
  if (player.isSpectator()) return
  if (usadas >= 2) return avisa('red', 'A areia não se mexe: você já renasceu duas vezes.')
  if (!Racas.getRaceFrom(player).getRace().isPresent()) return avisa('red', 'Escolha primeiro a raça desta vida.')
  if (!global.renascerSeguro(level, player.blockPosition())) return avisa('red', 'Aqui não é seguro renascer. Vá para um lugar mais calmo.')
  // Um tique depois, fora do uso do item: a tela de reencarnação abre limpa. A chance só é gasta se o Tensura conseguir zerar.
  level.server.scheduleInTicks(1, () => global.semDerrubar(() => {
    Pergaminho.resetEverything(player)
    contas.putInt(chave, usadas + 1)
    if (stack.damageValue + 1 >= stack.maxDamage) stack.shrink(1)
    else stack.damageValue = stack.damageValue + 1
    level['playSound(net.minecraft.world.entity.player.Player,net.minecraft.core.BlockPos,net.minecraft.sounds.SoundEvent,net.minecraft.sounds.SoundSource,float,float)'](null, player.blockPosition(), 'minecraft:item.totem.use', 'players', 1, 0.8)
    avisa('gold', usadas == 0 ? 'A Ampulheta virou. Resta uma chance.' : 'O último grão caiu. Esta vida é para valer.')
  }))
}
