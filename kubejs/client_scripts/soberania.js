// Soberania: Ferro e Mana — scripts de cliente (tooltips, visual).

// Avisa no tooltip quando um item tem receita alterada por uma trava cruzada.
ItemEvents.modifyTooltips(event => {
  const trava = '§6Soberania:§7 receita alterada (trava entre pilares)'
  ;[
    'minecolonies:blockhutguardtower',
    'minecolonies:blockhutuniversity',
    'create:mechanical_press',
    'ars_nouveau:imbuement_chamber',
    'create:brass_hand',
    'mekanism:metallurgic_infuser',
    'ae2:controller',
    'mekanismgenerators:fusion_reactor_controller',
    'mekanism:digital_miner',
    'ars_nouveau:enchanting_apparatus',
    'ars_nouveau:apprentice_spell_book',
    'ars_nouveau:archmage_spell_book',
    'irons_spellbooks:scroll_forge',
    'irons_spellbooks:arcane_anvil',
    'occultism:golden_sacrificial_bowl',
    'minecolonies:blockhutalchemist',
    'minecolonies:blockhutmysticalsite',
    'minecolonies:blockhutcombatacademy'
  ].forEach(id => event.add(id, trava))

  event.add('soberania:peca_de_mestre', [
    '§7Nenhuma máquina faz igual.',
    '§6Ferreiro da colônia§7: 2 por encomenda; a partir do nível 3, 4.',
    '§8À mão também dá, com um cristal de monstro de 3.000 EP.'
  ])
  event.add('soberania:sigilo_arcano', [
    '§7A tinta ainda se mexe.',
    '§dFeiticeiro da colônia§7 (nível 2): 2 por encomenda; a partir do nível 4, 4.',
    '§8À mão também dá, com um cristal de monstro de 3.000 EP.'
  ])
  event.add('soberania:coracao_do_reino', [
    '§7Ferro e mana batendo no mesmo compasso.',
    '§7O cristal do centro só cai de monstros com §c9.000 EP§7 ou mais.',
    '§8Abre o que há de maior em cada pilar.'
  ])

  ;[['do_reino', 'Prova de que há casa, povo e guarda.'], ['de_ferro', 'Prova de que o reino trabalha enquanto dorme.'],
    ['de_mana', 'Prova de que a magia aqui tem escola.'], ['dos_mundos', 'Prova de que a fronteira passou do mapa.']].forEach(r => event.add('soberania:regalia_' + r[0], [
    '§7' + r[1],
    '§8Só o capítulo A Coroa entrega. São três de cada família.'
  ]))
  event.add('soberania:coroa_de_ferro_e_mana', [
    '§7Não dá poder nenhum. Conta que você já tinha.',
    '§8Doze Regalias, um Coração do Reino e muita gente.'
  ])

  event.add('soberania:livro_da_soberania', [
    '§7Por onde começar, o que fazer e aonde chegar.',
    '§8Clique com o botão direito para abrir.'
  ])
  event.add('akashictome:tome', [
    '§7Os manuais de todos os mods, num livro só.',
    '§8Clique com o botão direito para escolher um. Para voltar ao Tomo, bata no ar com o livro na mão.'
  ])
  event.add('soberania:ampulheta_do_renascimento', [
    '§7Escolha de novo a sua raça e as suas habilidades. §6Duas vezes§7 por jogador.',
    '§cApaga raça, habilidades, EP e o ponto de retorno.',
    '§7Itens, colônia e missões ficam.',
    '§8Segure o botão direito por 3 segundos.'
  ])

  event.add('soberania:selo_de_vassalagem', [
    '§7Use num súdito que você nomeou, dentro da sua colônia.',
    '§7Ele jura lealdade e vai morar na Taverna como visitante;',
    '§7contratado, vira cidadão sem perder a aparência que tinha.'
  ])
})

// O EMI não mostra as receitas dos artesãos da colônia; estas páginas contam como encomendar. Até ~10 linhas de 26 letras, senão o EMI corta.
RecipeViewerEvents.addInformation('item', event => {
  event.add('soberania:peca_de_mestre', [
    'Ferreiro da colônia: 4 ferros + 2 ligas de andesito = 2 peças (4 com a cabana no nível 3).',
    'Precisa da pesquisa na Universidade.',
    'À mão: pede um Cristal Mágico de Qualidade Média, de monstros com 3.000 EP ou mais.'
  ])
  event.add('soberania:sigilo_arcano', [
    'Feiticeiro da colônia, nível 2: 2 papéis + 2 lápis-lazúli + 1 Gema de Fonte = 2 sigilos (4 no nível 4).',
    'À mão: pede um Cristal Mágico de Qualidade Média, de monstros com 3.000 EP ou mais.'
  ])
  event.add('soberania:coracao_do_reino', [
    'Junta o Ferreiro, o Feiticeiro e o cristal de um monstro com 9.000 EP ou mais.',
    'Abre o Controlador ME, a Mineradora Digital, o reator de fusão e o livro de Arquimago.',
    'Só o primeiro Controlador ME gasta um.'
  ])
  ;['do_reino', 'de_ferro', 'de_mana', 'dos_mundos'].forEach(r => event.add('soberania:regalia_' + r, [
    'Prêmio de quest, no capítulo A Coroa.',
    'São três de cada família. Doze viram a Coroa de Ferro e Mana.'
  ]))
})
