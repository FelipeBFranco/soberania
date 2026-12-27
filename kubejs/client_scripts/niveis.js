// Soberania: Ferro e Mana. Onde se acha e para que serve cada metal do reino.
ItemEvents.modifyTooltips(event => {
  const NIVEIS = [
    ['stiflerita', 'a', 'allthemodium', '§7O ferro negro da Tecnocracia Stifler.', '§8No fundo do mundo, enterrado na ardósia. Pede ferramenta de nível netherita.', '16', '§7Botas: sem dano de queda.'],
    ['velarita', 'a', 'vibranium', '§7O cristal que o Concílio de Velaris diz ter perdido.', '§8No Nether, enterrado na pedra vermelha. Pede picareta de Stiflerita.', '32', '§7Peitoral: imune à lava e ao fogo do mundo. Elmo: respira na água.'],
    ['soberanio', 'o', 'unobtainium', '§7Ferro e mana no mesmo lingote.', '§8Nas ilhas de fora do End, enterrado. Pede picareta de Velarita.', '64', '§7Peitoral: voo livre e imune à lava e ao fogo do mundo. Elmo: respira na água.']
  ]
  NIVEIS.forEach(n => {
    ;['minerio_de_' + n[0], n[0] + '_brut' + n[1]].forEach(i => event.add('soberania:' + i, [n[3], n[4]]))
    event.add('soberania:decreto_de_' + n[0], ['§7O Imperador permite: forje.', '§8Molde da mesa de ferraria. Cada peça gasta um.'])
    event.add(['soberania:elmo_de_' + n[0], 'soberania:peitoral_de_' + n[0], 'soberania:calca_de_' + n[0], 'soberania:botas_de_' + n[0]], n[6])
    event.add('ironfurnaces:' + n[2] + '_furnace', ['§7Funde §f' + n[5] + '§7 itens de uma vez.', '§8Queima carvão. Com a melhoria Fábrica, usa energia; com a Gerador, produz.'])
  })
  event.add('soberania:liga_da_coroa', ['§7Tecnocracia, magia e reino, fundidos.'])
  event.add('soberania:cetro_da_coroa', ['§7Picareta, machado, pá, enxada e espada. Nunca quebra.', '§8Agachado, ara a terra; de pé, abre caminho.'])
})
