"""Gera o Livro da Soberania (Modonomicon): dados em soberania-data e textos em soberania-pt-br. Uso: python tools/gerar_livro.py
Edite os textos AQUI, nunca nos JSON. Página de texto cabe ~300 letras com título; com imagem, ~110."""
import json, os, re, shutil
R = os.path.dirname(os.path.abspath(__file__)) + '/../config/openloader/packs/'
D = R + 'soberania-data/data/soberania/modonomicon/books/livro/'; L = R + 'soberania-pt-br/assets/soberania/lang/'
T = lambda titulo, texto: {'type': 'text', 'title': titulo, 'text': texto}
def F(img, texto='', titulo=''): return {'type': 'image', 'images': [f'soberania:textures/gui/livro/gravura_{i}.png' for i in img.split()], 'border': False, 'title': titulo, 'text': texto}
def I(item, titulo, texto): return {'type': 'spotlight', 'item': {'item': item}, 'title': titulo, 'text': texto}
def C(receita, texto='', segunda=None): return {'type': 'crafting_recipe', 'recipe_id_1': receita, 'text': texto, **({'recipe_id_2': segunda} if segunda else {})}
def E(ent, nome, texto, escala=.8): return {'type': 'entity', 'entity_id': ent, 'name': nome, 'text': texto, 'scale': escala}
def ir(texto, destino): return f'[{texto}](entry://soberania:livro/{destino})'
N = '\\\n\\\n'  # parágrafo
# Onde nascem os companheiros e como é o Okami: textos só aqui. Mudou no mod, troque e gere de novo.
NASCIMENTO = '**Lycanroc:** montanhas e colinas\\\n**Arcanine:** savana, deserto e ermo\\\n**Ninetales:** planície e savana\\\n**Espeon:** flores, bétulas, cerejeiras e pântano\\\n**Umbreon:** taiga, neve e floresta escura\\\n**Litten:** selva e bambuzal' + N + '**Okami:** só no Aether, no templo dele.'
OKAMI_TEMPLO = 'Procure no **Aether** uma ilha alta com um portal vermelho e um enorme **disco de sol**. Conte com um voo de várias centenas de blocos: leve um jeito de voar, ou blocos para a ponte.' + N + 'Suba a escadaria até a arena. O altar fica no centro. Um templo, um Okami.'
OKAMI_ALTAR = 'O Okami dorme ao lado do **Altar do Sol**. Clique no altar e ele acorda: chame os amigos antes.' + N + 'Se todos caírem ou fugirem, ele volta a dormir com a vida cheia. Depois de vencido, o altar descansa **30 minutos**.'
OKAMI_LUTA = 'São **quatro fases**. Laranja no chão machuca, **azul** protege.' + N + '**1.** Mordida, investida e varrida\\\n**2.** Espadas do céu e ondas: pule\\\n**3.** Quebre o escudo antes que exploda\\\n**4.** O disco vira sol: corra para o azul' + N + 'Quem voa atrai as espadas. Depois de **10 minutos**, o chão queima.'
OKAMI_DOMAR = 'Clique no Okami vencido com a **sua** Brasa do Sol. Ele aceita sempre, sem osso e sem sorte, e há **um para cada um que lutou**. Perdeu a brasa? Toque o altar. Depois, carne e osso só curam: ele **não tem filhotes**.'
# capítulo: (id, nome, ícone, [ (id, nome, descrição, ícone, x, y, forma, pais, páginas) ])   forma: 0 quadrado, 1 estrela, 2 redondo; ouro = principal
LIVRO = [
 ('comeco', 'Comece aqui', 'soberania:livro_da_soberania', 'comeco', [
  ('bem_vindo', 'Bem-vindo', 'O que é este mundo', 'soberania:livro_da_soberania', 0, 0, (1, 1), [], [
    F('emblema', 'Um modpack brasileiro sobre reencarnar fraco e terminar com uma coroa.'),
    T('Soberania', 'Você morreu e acordou aqui, num mundo em que até a pedra tem magia.' + N + 'A ideia é uma só: **ficar forte, juntar súditos e erguer um reino** com máquinas e magia trabalhando juntas.' + N + 'Não existe ordem obrigatória. Este livro só mostra os caminhos.'),
    T('Os quatro pilares', '**Reino:** uma colônia viva, com gente que mora e trabalha.' + N + '**Ferro:** máquinas, energia e automação.' + N + '**Mana:** feitiços, rituais e os seus poderes.' + N + '**Mundo:** masmorras, chefes e outras dimensões.'),
    T('Está perdido?', 'Leia ' + ir('A sua primeira hora', 'comeco/primeira_hora') + '.' + N + 'Não gostou da raça ou das habilidades? Veja ' + ir('Nascer de novo', 'comeco/renascer') + '.' + N + 'Sem ideia do que fazer? Abra ' + ir('Cardápio de ideias', 'coroa/ideias') + '.' + N + 'Aperte **L** para o livro de missões: siga as **Eras**, uma por vez. Ele dá recompensas.')]),
  ('primeira_hora', 'A sua primeira hora', 'Seis passos, sem pressa', 'minecraft:clock', 2, 0, (0, 0), ['bem_vindo'], [
    T('Passo a passo', '**1.** Madeira, ferramentas de pedra, comida e cama. As noites aqui são perigosas.' + N + '**2.** Aperte **L** e pegue a primeira missão: ela dá comida, tochas e uma Pedra de Teletransporte.' + N + '**3.** Aperte **K** para ver sua raça, seu poder e suas habilidades.'),
    T('Depois', '**4.** Desça a uma caverna, entre as camadas 0 e 40, e quebre Minério Mágico. Picareta de pedra basta.' + N + '**5.** Mate monstros até ter 500 EP, e depois 2.000.' + N + '**6.** Dê nome a uma criatura e funde a colônia. Aí o jogo de verdade começa.'),
    I('tensura:low_quality_magic_crystal', 'Cristal Mágico', 'Sai do Minério Mágico e dos monstros. Guarde: máquinas, magias e o Selo de Vassalagem usam. Monstros mais fortes soltam cristais melhores.'),
    I('waystones:waystone', 'Obelisco', 'Faça um perto de casa e clique nele. A Pedra de Teletransporte traz você de volta de qualquer lugar.')]),
  ('renascer', 'Nascer de novo', 'Duas chances de trocar tudo', 'soberania:ampulheta_do_renascimento', -2, 0, (1, 1), ['bem_vindo'], [
    I('soberania:ampulheta_do_renascimento', 'A Ampulheta', 'Não gostou do que veio? Você tem **mais duas chances**.' + N + 'Segure o **botão direito por 3 segundos** com ela na mão. A tela de reencarnação volta e você escolhe raça e habilidade outra vez.'),
    T('O que você perde', 'Renascer apaga a vida atual **inteira**. Quanto antes usar, menos você perde:\n\n- raça e habilidades\n- EP, magia e aura\n- maestrias e reputação\n- a cama marcada como ponto de retorno'),
    T('O que fica', 'Itens, baús, construções, a colônia, os Obeliscos ativados e as missões feitas.' + N + 'Algumas raças nascem **em outro lugar do mundo**. Antes de virar a Ampulheta, ative um Obelisco e leve a Pedra de Teletransporte com você.'),
    T('Acabou a areia?', 'São duas por pessoa, para sempre: a Ampulheta de outro jogador não aumenta a sua conta.' + N + 'Depois disso só com o [Pergaminho de Reinício de Personagem](item://tensura:character_reset_scroll), que pede Magisteel Puro. É coisa de fim de jogo.')]),
  ('teclas', 'Teclas', 'As que valem decorar', 'minecraft:oak_sign', 0, 2, (0, 1), ['bem_vindo'], [
    T('Você', '**K** painel: raça, EP, habilidades\\\n**Z X C** habilidades 1, 2 e 3\\\n**Alt** troca o modo da habilidade\\\n**V** esquiva\\\n**Botão lateral do mouse** rola no chão\\\n**R** habilidade da raça\\\n**N** nomear uma criatura\\\n**L** livro de missões'),
    T('O resto', '**B** mochila\\\n**M** mapa; **J** marca o lugar\\\n**P** aproxima a visão\\\n**Crase** segure para minerar o veio\\\n**G** lança magia; **H** escolhe\\\n**O** livro de feitiços do Ars\\\n\\\nCom o mouse sobre um item: **R** mostra a receita, **U** mostra os usos.')]),
  ('tomo', 'O Tomo dos Guias', 'O outro livro da sua mochila', 'akashictome:tome', 2, 2, (0, 1), ['bem_vindo'], [
    I('akashictome:tome', 'Tomo dos Guias', 'Os **manuais dos mods**, num livro só. Clique com o botão direito e escolha.' + N + 'Para voltar ao Tomo, bata no ar com o livro na mão.'),
    T('Não leia tudo', 'São mais de quarenta manuais. Ninguém precisa ler todos.' + N + 'Abra o de um mod **quando for mexer nele**. Este livro aqui, o da Soberania, é o que mostra o caminho.' + N + 'Perdeu o Tomo? Um livro e uma estante fazem outro.')]),
  ('comodidades', 'O que o pack já faz', 'Menos trabalho para você', 'minecraft:chest', -2, 2, (0, 1), ['bem_vindo'], [
    T('Sem apertar nada', '**Morreu?** Os itens esperam na ' + ir('tumba', 'comeco/tumba') + ', no lugar da morte.' + N + '**Ferramenta quebrou?** Outra igual sai do inventário para a sua mão.' + N + '**Tem um ímã?** Os itens do chão vêm até você. **;** liga e desliga (**Ç** no teclado brasileiro).'),
    T('Com um clique', '**Organizar:** botão do meio do mouse, com o baú aberto.' + N + '**Colher:** botão direito na planta madura. Ela continua plantada.' + N + '**Árvore e veio inteiros:** segure a **crase** e quebre um bloco.' + N + 'Veja também ' + ir('Baús próximos', 'comeco/baus') + '.')]),
  ('baus', 'Baús próximos', 'Guardar sem abrir nada', 'minecraft:barrel', 0, 4, (0, 0), ['teclas'], [
    T('Duas teclas', 'Valem para baús, barris e mochilas a até **10 blocos** de você.' + N + '**[** guarda o item da mão onde já existe um igual\\\n**]** completa a pilha da mão' + N + 'No teclado brasileiro, são as teclas do **´** e do **[**, ao lado do **P**.'),
    T('Com Shift e Ctrl', '**Shift + [** guarda tudo que já tem um igual. A barra rápida fica com você.' + N + '**Shift + ]** completa as pilhas já começadas.' + N + '**Ctrl + [** guarda mesmo sem igual. Perto de máquinas evite: elas também contam como baú.'),
    T('Onde foi parar?', '**F12** acende os baús que têm o item da mão, a até 32 blocos. Verde é igual; azul é do mesmo tipo.' + N + 'Com uma tela aberta, vale o item sob o mouse.' + N + 'Em terra ou colônia dos outros não funciona: só para quem pode abrir os baús de lá.')]),
  ('roda', 'Roda de atalhos', 'Para o que não tem tecla', 'minecraft:compass', 2, 4, (0, 1), ['baus'], [
    T('Segure o =', 'Segure **=**, aponte e clique. A roda traz o que ficou sem tecla: acessórios, armadura cosmética, terminal sem fio, jato, lista de chefes, equipe e territórios.' + N + 'Algumas ações só funcionam com o item no corpo ou no inventário.'),
    T('Do seu jeito', '**Botão direito** numa ação faz dela a favorita: **=** passa a dispará-la direto.' + N + 'Para ver a roda de novo, segure **Alt direito** e aperte **=**.' + N + 'Para mudar a lista: Opções, Controles, Teclas, *KeyBind Bundles*, **Editar**.')]),
  ('tumba', 'A tumba e a chave', 'Morreu? Calma', 'tombstone:grave_key', -4, 2, (0, 0), ['comodidades'], [
    T('Nada se perde', 'Os itens ficam numa **tumba trancada**, no lugar da morte. Só você abre, e ela não some com o tempo.' + N + 'Você renasce com a **Chave do Túmulo**. Na mão, ela mostra onde a tumba está.' + N + 'O que a morte leva é metade da sua experiência.'),
    T('Voltar num instante', '**1.** Junte a chave com uma **Pérola do Ender**: na bancada, ou clicando com o botão direito com a pérola sobre a chave.\\\n**2.** Segure o botão direito com a chave: ela leva você até lá, mesmo de outra dimensão.\\\n**3.** Clique na tumba e pegue tudo.')]),
  ('amigos', 'Jogar com amigos', 'Um mundo, vários reinos', 'minecraft:cake', -2, 4, (0, 0), ['comodidades'], [
    T('Abrir a casa', 'Quem tem o computador mais forte abre o mundo e escolhe **Abrir para LAN**. Todos precisam da **mesma versão** do pack.' + N + 'Quer jogar no reino do amigo? Ele faz de você **oficial**, na Prefeitura. Quer o seu? Funde outro: cabem vários.'),
    T('Paz por padrão', 'Na sua colônia, quem é de fora não constrói, não abre baú e não fere você.' + N + 'Invasão só vem com o dono ou um oficial no jogo.' + N + 'Para brigar de verdade existe ' + ir('a guerra combinada', 'capital/guerra') + '.')]),
 ]),
 ('reino', 'Reino', 'minecolonies:blockhuttownhall', 'reino', [
  ('colonia', 'Fundar a colônia', 'Do acampamento à vila', 'minecolonies:blockhuttownhall', 0, 0, (1, 1), [], [
    F('reino', 'Tudo isto foi erguido por cidadãos. Você só aponta onde.'),
    T('Como fundar', '**1.** Faça um Acampamento de Suprimentos e coloque num terreno plano de 16 por 17.' + N + '**2.** No baú dele está a **Prefeitura**. Coloque-a onde o reino vai nascer.' + N + '**3.** Faça a **Cabana do Construtor**. É ele quem ergue todo o resto.'),
    T('Gente dá trabalho', 'Cidadãos comem, dormem e pedem ferramentas. A **Prancheta** mostra o que cada um precisa.' + N + 'Boa ordem: Construtor, Taverna, Lenhador, Fazendeiro, casas, Torre de Guarda.' + N + 'Com dez cidadãos a vila chama atenção, e os invasores vêm.')]),
  ('nomear', 'Dar um nome', 'O primeiro súdito', 'minecraft:name_tag', 2, -1, (0, 0), ['colonia'], [
    E('tensura:goblin', 'Goblin', 'Deixe a criatura com **menos de um quarto da vida**, olhe para ela e aperte **N**.'),
    T('Um presente caro', 'Dar nome a um monstro entrega a ele parte da sua magia. Ele fica mais forte, pode evoluir e passa a ser **seu**.' + N + 'Custa quase toda a sua magia, e você fica fraco por um tempo. Faça num lugar seguro.')]),
  ('vassalos', 'Vassalos', 'Seu monstro vira cidadão', 'soberania:selo_de_vassalagem', 4, 0, (1, 1), ['nomear'], [
    F('vassalos', 'Só existe aqui: o monstro que você nomeou vira morador da sua colônia.'),
    T('O juramento', '**1.** Tenha uma colônia com Taverna.' + N + '**2.** Leve o monstro nomeado para dentro dela.' + N + '**3.** Use o Selo nele. Ele jura lealdade e aparece na Taverna.' + N + '**4.** Contrate. Ele trabalha como qualquer cidadão, **com a cara que tinha**.'),
    C('soberania:ponte/selo_de_vassalagem', 'Uma receita faz dois Selos.'),
    T('A ficha dele', 'Clique com um Selo num vassalo que já é cidadão: aparecem nome, raça, classe, EP e habilidades. O Selo **não é gasto**.' + N + 'Os guardas da colônia deixam em paz os seus súditos.' + N + '**Dragão não jura:** o Selo se recusa. Veja ' + ir('Dragões', 'mundo/dragoes') + '.')]),
  ('oficios', 'Artesãos do reino', 'O que só a colônia faz barato', 'soberania:peca_de_mestre', 2, 1, (0, 0), ['colonia'], [
    I('soberania:peca_de_mestre', 'Peça de Mestre', 'O **Ferreiro** faz com ferro e liga de andesito, depois da pesquisa na Universidade. Abre a Mão de Latão, o Infusor Metalúrgico e mais.'),
    I('soberania:sigilo_arcano', 'Sigilo Arcano', 'O **Feiticeiro** no nível 2 faz com papel, lápis-lazúli e Gema de Fonte. Abre o Livro de Mago, a Forja de Pergaminhos e mais.'),
    T('Encomende', 'Use a **Caixa postal** da colônia para pedir.' + N + 'Quanto maior o nível da cabana, mais peças por encomenda.' + N + 'Sem colônia também dá, à mão, mas pede o cristal de um monstro com 3.000 EP ou mais.'),
    I('mekanism:steel_casing', 'O Mecânico', 'No nível 2, a **Cabana do Mecânico** monta o miolo das máquinas do Mekanism, do Ender IO e do Industrial Foregoing.' + N + 'Saem **dois** pelo preço de um. Se vai montar fábrica, contrate um.')]),
  ('vigia', 'Colono parado?', 'A lista do que eles esperam', 'minecolonies:clipboard', 0, 2, (0, 0), ['colonia'], [
    T('Pergunte ao reino', 'Digite **/soberania colonos**. A lista mostra:\n\n- o que cada um espera de você\n- por que cada parado está parado\n- onde alguém fica preso, com as coordenadas\n\nDe manhã, se houver algo a resolver, o dono e os oficiais recebem um aviso com **[Ver]**.'),
    T('Chuva não é desculpa', 'Aqui os colonos **trabalham na chuva**. O que para todo mundo é noite e invasão.' + N + 'Sem motivo na lista? Olhe o ícone sobre a cabeça dele e abra a **Prancheta**: pedido em aberto é item faltando.'),
    T('O caminho', 'Ligue as cabanas com **estrada**: caminho de terra, cascalho, tijolos de pedra, tábuas ou os caminhos do Macaw\'s. Pedregulho não conta.' + N + 'Ponte com **3 blocos** de largura e porta comum. Porta de garagem e portão duplo, para eles, são parede.')]),
  ('terra', 'A sua terra', 'Onde fundar e quem manda', 'minecraft:oak_fence_gate', 0, -2, (0, 1), ['colonia'], [
    T('Longe do centro', 'A colônia precisa ficar a **250 blocos** ou mais do ponto onde se nasce. A partir da praça da ' + ir('Capital', 'capital/capital') + ', conte uns 300.' + N + 'Quem não é da colônia não constrói, não quebra, não abre baú nem reivindica o terreno. Explosão não tira bloco.'),
    T('O que vem junto', 'Fundou? O mundo nota:\n\n- você escolhe ' + ir('o seu governo', 'capital/governo') + '\n- uma nação manda ' + ir('um emissário', 'capital/emissario') + '\n- com o tempo, alguém pode mandar ' + ir('um ultimato', 'capital/ultimato') + '\n\nO tempo do reino só corre com alguém dele no jogo.')]),
 ]),
 ('capital', 'Império e nações', 'tensura:gold_coin', 'coroa', [
  ('capital', 'A Capital', 'Tecnocracia Stifler', 'create:brass_casing', 0, 0, (1, 1), [], [
    T('Onde você nasce', 'Em mundo novo, você acorda na praça da **Capital**, sede da **Tecnocracia Stifler**: muralha, engrenagens, cristal e um trem suspenso.' + N + 'Ao sul da praça fica a **Engrenagem das Duas Metades**: uma de cobre, a outra de cristal, porque a Tecnocracia só anda com as duas.' + N + 'Lá dentro não nasce monstro, ninguém se fere em briga de jogador e nada explode. Portas e baús abrem, mas não dá para construir nem quebrar.'),
    T('O que há nela', '**Norte:** a ' + ir('cidadela', 'capital/cidadela') + ' do Imperador, a academia e a indústria\\\n**Oeste:** guilda, quartel e taverna\\\n**Leste:** forja, estação e alquimista\\\n**Sul:** ' + ir('a feira', 'capital/feira') + ' e a padaria' + N + 'Perdeu-se? **/soberania capital onde**.'),
    T('Voltar ao Império', 'De onde estiver, até de outro mundo, digite **/soberania imperio**.' + N + 'Um **círculo mágico** se abre em volta de você. Em **10 segundos** ele desfaz o seu corpo e o refaz no meio da praça.' + N + 'Dá para andar enquanto espera. Mas **qualquer dano quebra o círculo**: chame de novo a salvo.'),
    T('Olhe para cima', 'Cada prédio tem um **letreiro de luz** com o nome. Chegue perto e ele conta o que se faz ali.' + N + 'Nas lojas, letreiro **dourado** vende a você; letreiro **roxo** compra de você.' + N + 'E porta dupla agora abre inteira com um clique só, na cidade e no mundo todo.'),
    T('Mundo antigo', 'A cidade só aparece sozinha em **mundo novo**. Quem já tinha uma Capital continua com a dela.' + N + 'Num mundo sem cidade, quem tem comandos liberados pode erguer uma com **/soberania capital fundar**. Faça uma cópia do mundo antes.')]),
  ('cidadela', 'A cidadela', 'O trono do Imperador Nero', 'create:precision_mechanism', 2, -2, (1, 0), ['capital'], [
    T('Ao norte da praça', 'Atravesse a esplanada, suba a escadaria entre os dois autômatos e passe pelo portal do relógio. O trono fica no fim do **tapete roxo**.' + N + 'A nave de um lado é da engenharia; a do outro, da magia. Pode entrar: o castelo está aberto a quem vem em paz.'),
    T('Imperador Nero', 'Ele recebe **sentado no trono**, de armadura tecnológica, com a **Roda do Dharma** girando sobre a cabeça.' + N + 'Dá os ' + ir('cinco serviços', 'capital/servicos') + ', registra ' + ir('o seu governo', 'capital/governo') + ' e fala das ' + ir('outras nações', 'capital/nacoes') + '.'),
    T('Roda e arma', 'A roda gira devagar, mesmo com ele parado. Uma igual pode ser sua: ' + ir('Adaptabilidade', 'mana/adaptabilidade') + '.' + N + 'Ao lado do trono flutua o **Desmontador Arcano**, a arma dele: um Desintegrador Atômico forjado pelo reino, em aço negro e latão, com motor de cristal e lâmina de energia violeta. Mais alto que o próprio Imperador, e só dele.' + N + 'Não se fabrica, não se compra e não se pede emprestado.'),
    T('A corte', '**Otto Rendel**, conselheiro engenheiro: por onde começar com máquinas. Ele também as vende.' + N + '**Lúcio Arcano**, mago da corte: por onde começar com magia, e o que é o despertar. Vende livros, cajados e anéis.' + N + 'Os dois ficam na sala do trono.')]),
  ('guardas', 'A Guarda Imperial', 'O Fuzil Arcano', 'minecraft:shield', 4, -2, (0, 0), ['cidadela'], [
    T('Quem vigia', 'São vinte e quatro: na escadaria, no portal, na sala do trono e nos quatro portões.' + N + 'Clique em um para conversar: cada vez ele diz uma coisa, e também onde fica o Imperador. De vez em quando um deles **fala sozinho**.' + N + 'A chefe é a **General Valka Ferraz**, no pátio do castelo. Ela vende armas e armaduras.'),
    T('O Fuzil Arcano', 'É a arma da Guarda: metal de fábrica e cristal de mana.' + N + 'Os guardas **não atiram**. Quem barra as criaturas é a ' + ir('Barreira do Reino', 'capital/barreira') + ', e a cidade não deixa ninguém ferir nem quebrar.' + N + 'O fuzil não tem receita e não se compra. É do uniforme.')]),
  ('barreira', 'A Barreira do Reino', 'Nenhum maligno entra', 'minecraft:amethyst_cluster', 6, -2, (1, 0), ['guardas'], [
    T('O véu roxo', 'Em volta de toda a Capital há um véu de **favos de luz roxa**, do fundo da terra ao alto do céu. De longe, quase não se vê.' + N + 'Criatura maligna que encosta nele fica presa, brilha em roxo e **se desfaz em poeira**. Voando, cavando ou se teleportando, dá no mesmo.'),
    T('Sem recompensa', 'O que a barreira desfaz não deixa item nem experiência, e não conta como caça sua. Quem quer lutar, luta do lado de fora.' + N + 'Flecha de maligno também se apaga no véu. E **nenhum monstro nasce** na cidade.'),
    T('Quem passa', 'Jogadores de **qualquer raça**, moradores, colonos e guardas.' + N + 'Criaturas domadas, nomeadas ou invocadas por alguém, e as **sombras** do Domador.' + N + 'Goblins, orcs e lagartos em paz também são bem-vindos. Quem chega atacando, não.')]),
  ('moradores', 'Moradores e lojas', 'Quem vende o quê', 'minecraft:emerald', 2, 0, (0, 0), ['capital'], [
    T('Conversar', 'Clique com o **botão direito**. Responda com o mouse ou com os números do teclado.' + N + 'Várias pessoas podem falar e comprar com o mesmo morador ao mesmo tempo.' + N + 'Eles vendem. Quem **compra** de você são cinco pessoas da ' + ir('feira', 'capital/feira') + '.'),
    T('No comércio', '**Bruna do Malho**, ferreira: metais e ferramentas\\\n**Seu Anselmo**, padeiro\\\n**Zuleica**, alquimista: poções\\\n**Dona Firmina**, taverneira: comida e boatos\\\n**Tobias**, ' + ir('cambista', 'capital/moedas') + N + '**Irmão Lauro**, o sacerdote, explica o que houve com o seu corpo.'),
    T('Caio das Rotas', 'Na praça, ele vende o caminho até vilas, torres e ruínas.' + N + 'Você recebe um **mapa com um X** e um ponto no minimapa. Se ele não achar nada por perto, não cobra.')]),
  ('feira', 'A feira', 'Comprar e vender', 'minecraft:hay_block', -2, 0, (1, 1), ['capital'], [
    T('Duas alas', 'Fica ao **sul da praça**. Na ala oeste você **compra**; na leste, você **vende**.' + N + 'Construção, sementes, peças, mana e comida ficam na ala. Flores, bichos, mochilas e relíquias, nas bancas da praça.' + N + 'A loja paga e dá o troco sozinha.'),
    T('Venda a colheita', '**Zeferino:** colheita, fruta e prato pronto\\\n**Dagmar Filão:** minérios e metais\\\n**Tomé Cavaco:** madeira e pedra\\\n**Rurik Presa:** espólios de monstro\\\n**Professora Selene:** curiosidades de outros mundos' + N + 'Sua fazenda já paga as contas. Esmeralda, ninguém compra.'),
    T('O limite do dia', 'O preço cai conforme você vende do mesmo item: cheio, depois 70 e depois 40 por cento. Leve **de tudo um pouco**.' + N + 'Cada comprador tem uma bolsa por jogador. As cinco juntas pagam **940 bronzes por dia**.' + N + 'Virou o dia do jogo, há moeda e estoque de novo. Dormir conta.')]),
  ('moedas', 'Moedas', 'Quanto vale cada uma', 'tensura:silver_coin', 4, 0, (0, 1), ['moradores'], [
    T('A conta', '**10 bronzes** = 1 prata\\\n**25 pratas** = 1 ouro\\\n**10 ouros** = 1 estelar' + N + 'O cambista fica com uma moeda a mais para juntar pequenas numa grande. Desfazer é de graça.'),
    T('Moeda dos outros', 'Cada ' + ir('nação', 'capital/nacoes') + ' tem a sua. Ela só serve para comprar de lá, ou para trocar no cambista da Capital.' + N + 'O valor sobe e desce com a sorte da nação. Veja quanto vale hoje em **/soberania mundo**.')]),
  ('servicos', 'Serviços e contratos', 'Trabalho pago em moeda', 'minecraft:writable_book', 6, 0, (0, 0), ['moedas'], [
    T('Os cinco serviços', 'O Imperador tem cinco pedidos, um depois do outro:\n\n- limpar a estrada\n- encher o celeiro\n- visitar a vila vizinha\n- fundar a sua colônia\n- derrubar um posto de saqueadores\n\nSão opcionais. Volte a ele para entregar cada um.'),
    T('A guilda', 'No balcão da casa da guilda, **Mestra Odila** registra aventureiros e mostra os **contratos**: entrega, caça e visita, do rank F ao S.' + N + 'Pegue um papel, cumpra e volte para receber.' + N + 'Na caça, o que um amigo derruba a até 32 blocos também conta.'),
    T('Na sua tela', 'O serviço que você aceita fica na **lateral esquerda**, com o quanto falta. Cumprido, ele diz com quem falar.' + N + 'Vale para o Imperador, as nações, a guilda e os anões. As missões do livro (**L**) têm o canto delas.' + N + 'Quer esconder? Em Controles há uma tecla para isso. Ela vem sem marcação.')]),
  ('governo', 'O seu governo', 'Rei, Imperatriz ou Engenheiro', 'minecraft:white_banner', 0, -2, (0, 1), ['capital'], [
    T('Quatro nomes', '**Reino:** Rei, Rainha\\\n**Império:** Imperador, Imperatriz\\\n**Teocracia:** Sumo Sacerdote, Suma Sacerdotisa\\\n**Tecnocracia:** Grão-Engenheiro, Grã-Engenheira' + N + 'É só o nome: nenhum é mais forte. Sem escolha, fica Reino.'),
    T('Como escolher', 'O chat pergunta quando você funda a colônia. Clique no título.' + N + 'Para mudar depois: **/soberania governo**, ou fale com o Imperador. Só quem fundou escolhe.' + N + 'O título aparece nas notícias, e os emissários passam a usá-lo.')]),
  ('nacoes', 'Três bandeiras', 'Elas vivem sem você', 'minecraft:red_banner', 0, 2, (1, 1), ['capital'], [
    T('Os vizinhos', '**Concílio de Velaris:** magos. Costumam cumprir o que assinam.' + N + '**Clãs de Drakmor:** bárbaros. São os mais rápidos a mandar um exército.' + N + '**Liga de Ouro de Sarvessa:** mercadores. Preferem comprar você a brigar com você.'),
    T('O mundo anda', 'As nações brigam, enriquecem e trocam de governante, com você ou sem você. As notícias chegam no chat como **[Mundo]**.' + N + '**/soberania mundo** mostra cada uma: o humor com você, o que produz, o que falta, o valor da moeda e onde fica o ' + ir('posto', 'capital/posto') + '.'),
    T('Elas lembram', 'Cada nação guarda o que você fez, de bom e de ruim.' + N + 'Aliar-se a uma incomoda as inimigas dela. Cabem **duas alianças** ao mesmo tempo: escolha bem.')]),
  ('emissario', 'O emissário', 'Alguém bate à porta', 'minecraft:paper', 2, 2, (0, 0), ['nacoes'], [
    T('Quem é esse?', 'Um dia depois da fundação, a nação mais próxima manda alguém até a sua **Prefeitura**.' + N + 'Ele propõe comércio, aliança, tributo ou paz. Responde o **dono** ou um **oficial**.' + N + 'Ele espera **três dias**. Ir embora sem resposta deixa a corte dele ofendida.'),
    T('Com tratado', 'Aceitou comércio? O emissário fica morando perto da Prefeitura e cuida das ' + ir('cargas', 'capital/cargas') + ' e dos ' + ir('trabalhos', 'capital/posto') + '.' + N + 'Paz assinada vale 30 dias. Aliado ajuda quando vem um ' + ir('cerco', 'capital/cerco') + '.')]),
  ('cargas', 'Cargas e caravana', 'Comércio com lhamas', 'minecraft:lead', 4, 2, (0, 0), ['emissario'], [
    T('Mandar e encomendar', 'Fale com o emissário que ficou:' + N + '**Mandar carga:** 64 do que falta lá. Pagam na moeda deles.' + N + '**Encomendar:** 64 do que eles fazem. Você paga na moeda deles.' + N + 'Uma carga por vez em cada sentido.'),
    T('A viagem', 'Um caravaneiro com **duas lhamas** vem à Prefeitura buscar ou trazer.' + N + 'Leva dias, e às vezes há bandidos: eles ficam com metade. Em tempo de guerra é mais comum.' + N + 'Quer evitar? Leve em mãos até o ' + ir('posto', 'capital/posto') + '.')]),
  ('posto', 'Posto e trabalhos', 'A porta de cada nação', 'minecraft:campfire', 6, 2, (0, 1), ['cargas'], [
    T('Posto de fronteira', 'Cada nação tem um, nas coordenadas de **/soberania mundo**. Ele aparece quando alguém chega perto pela primeira vez.' + N + 'Com tratado, a carga entregue ali em pessoa paga **um quarto a mais** e não encontra bandido.'),
    T('Trabalho', 'Emissários e guardas de posto pagam, na moeda deles, por caçar o que assombra as estradas.' + N + 'Um trabalho por jogador, com **cinco dias** de prazo. O que um amigo caçar a até 32 blocos de você também conta.')]),
  ('ultimato', 'Ultimato', 'Pagar, regatear ou jurar', 'minecraft:iron_sword', 2, 4, (0, 0), ['emissario'], [
    T('Ninguém ataca sem avisar', 'A nação com rancor manda um emissário com um preço em pratas e **três dias** de prazo.' + N + '**Pagar:** duas semanas de trégua.' + N + '**Regatear:** uma vez só. Cede quem está em guerra, tem palavra ou vê que você tem aliados.' + N + '**Recusar:** prepare o ' + ir('muro', 'capital/cerco') + '.'),
    T('Jurar lealdade', 'Você vira vassalo da nação: paga um tributo pequeno por semana e ganha **comércio e proteção**.' + N + 'Deixar de pagar quebra o juramento e faz um inimigo que não esquece.' + N + 'O contrário também existe: os ' + ir('seus vassalos', 'reino/vassalos') + '.')]),
  ('cerco', 'O cerco', 'Ao cair da noite', 'minecraft:crossbow', 4, 4, (0, 0), ['ultimato'], [
    T('Quando vem', 'Recusou o ultimato? O exército chega ao **cair da noite** do dia seguinte. A notícia avisa.' + N + 'Só colônia já crescida é atacada, no máximo uma vez a cada duas semanas do jogo, e nunca com todo mundo fora.' + N + 'Eles arrombam portas, mas não quebram a construção.'),
    T('Como aguentar', '- Torre de Guarda e Quartel com gente dentro\n- muro, luz e portão fechado\n- vassalos fortes por perto\n- **aliados:** cada um corta o caminho de parte da tropa\n\nSe a colônia não estava pronta, o exército espera algumas noites e desiste.')]),
  ('guerra', 'Guerra entre reinos', 'Só com o aceite dos dois', 'minecraft:netherite_sword', 0, 4, (0, 0), ['nacoes'], [
    T('O desafio', '**/soberania guerra desafiar** *pratas reino*' + N + 'O outro responde com **/soberania guerra aceitar** ou **recusar**, em 5 minutos. Os dois apostam a mesma prata, de 0 a 500.' + N + 'Aceitou? Um minuto para se preparar.'),
    T('A luta', 'Cada adversário derrotado vale **um ponto**. Vence quem fizer **7**, ou quem estiver na frente em 15 minutos, e leva tudo.' + N + 'Ninguém perde item: quem cai acorda na própria Prefeitura. Nada se quebra, e a Capital fica de fora.')]),
 ]),
 ('ferro', 'Ferro', 'create:cogwheel', 'ferro', [
  ('create', 'Primeiras máquinas', 'Água, eixo e engrenagem', 'create:water_wheel', 0, 0, (1, 1), [], [
    I('create:andesite_alloy', 'Liga de Andesito', 'Ferro com andesito. É a base de toda máquina simples: eixos, engrenagens, rodas. Faça bastante.'),
    T('Força de graça', '**1.** Roda d\'Água num rio.' + N + '**2.** Eixos levam o giro até a oficina.' + N + '**3.** Prensa Mecânica transforma lingote em placa. A nossa pede um Cristal Mágico.' + N + 'Segure **W** sobre uma máquina do Create para ver uma animação de como usar.')]),
  ('energia', 'Energia e fábricas', 'Mekanism e Immersive', 'mekanism:metallurgic_infuser', 2, 0, (0, 0), ['create'], [
    I('mekanism:metallurgic_infuser', 'Infusor', 'A porta do **Mekanism**: dobra, triplica e quintuplica minério, e leva até a fusão. Pede uma Peça de Mestre.'),
    T('E mais ferro', '**Immersive Engineering:** fornos de coque, aço, fios e máquinas gigantes.' + N + '**Mineradora Digital:** busca sozinha os minérios que você escolher. É o sonho do meio do jogo, e pede um Coração do Reino.')]),
  ('ae2', 'Tudo num lugar só', 'Armazenamento digital', 'ae2:controller', 4, 0, (0, 0), ['energia'], [
    I('ae2:controller', 'Controlador ME', 'O **Applied Energistics 2** guarda tudo numa rede e fabrica sob encomenda.' + N + 'O primeiro controlador pede um Coração do Reino. Os seguintes saem dele, sem gastar outro.'),
    T('Antes disso', 'O **Terminal de armazenamento** (do Tom) junta todos os seus baús numa tela, e é barato.' + N + 'Mochilas e barris melhoráveis resolvem o resto. **Ctrl + I** abre o terminal sem fio.')]),
  ('fabricas', 'Outras fábricas', 'Escolha uma e vá fundo', 'enderio:alloy_smelter', 0, 2, (0, 1), ['create'], [
    T('Um mundo de máquinas', 'São muitas, e você **não precisa de todas**. Cada família resolve quase tudo do seu jeito. Comece por uma.' + N + 'A primeira máquina de cada uma pede uma Peça de Mestre ou um cristal de monstro. Depois disso, o caminho é livre.'),
    T('Qual é a sua?', '**Ender IO:** compacto, com cabos que dividem o mesmo bloco.' + N + '**Industrial Foregoing:** fazenda, criação e plástico.' + N + '**PneumaticCraft:** ar comprimido, drones e elevadores.' + N + '**Modern Industrialization:** do vapor à fábrica gigante, devagar e sempre.'),
    T('E tem mais', '**Oritech:** máquinas grandes, animadas e com braços.' + N + '**Actually Additions:** cristais e lasers de energia.' + N + '**Powah** e **Extreme Reactors:** energia, da fornalha ao reator.' + N + 'Os metais são os mesmos em todas: o aço de uma serve na outra.')]),
  ('sem_fim', 'Recurso sem fim', 'O luxo de quem já reina', 'mysticalagriculture:infusion_altar', 2, 2, (1, 0), ['energia'], [
    T('Cada um pede um Coração', 'Estas máquinas produzem para sempre. Por isso cada uma leva um **Coração do Reino**:\n\n- Altar de Infusão: plantar ferro e diamante\n- Câmara de Simulação: espólio sem luta\n- Quarry Plus: cava sozinha\n- Base de Laser de Minério\n- Duplicador de Mobs'),
    T('O que elas não fazem', 'Monstros do mundo de Tensura e chefes **não podem ser copiados**. Alma, EP e troféu só saem de luta de verdade.' + N + 'E nenhuma máquina copia item: o que é raro continua raro.')]),
  ('espaco', 'Foguetes', 'A Lua fica logo ali', 'ad_astra:nasa_workbench', 4, 2, (0, 0), ['ae2'], [
    I('ad_astra:nasa_workbench', 'Bancada da NASA', 'É nela que se monta o foguete do **Ad Astra**. Pede aço e uma Peça de Mestre.' + N + 'Leve traje espacial, oxigênio e combustível para a volta. Principalmente para a volta.'),
    T('Lá em cima', 'Lua, Marte, Vênus, Mercúrio e além. Cada um tem o seu minério e a sua gravidade.' + N + 'Você também pode montar uma estação espacial e olhar o reino de cima.')]),
 ]),
 ('mana', 'Mana', 'ars_nouveau:novice_spell_book', 'mana', [
  ('ep', 'O seu poder', 'EP, raça e evolução', 'tensura:magic_stone', 0, 0, (1, 1), [], [
    T('O que é EP', '**Pontos de Existência:** é o quanto você existe. Todo ser tem, e mostra quem ganha de quem.' + N + 'Sobe matando monstros, comendo carne de monstro e treinando habilidades.' + N + 'Se o EP do outro for dez vezes o seu, a estratégia certa se chama *outro dia*.'),
    T('Evoluir', 'Cada raça tem um caminho próprio: goblin vira hobgoblin, orc vira orc superior, e assim por diante.' + N + 'No painel **K** você vê o que falta para a próxima forma.' + N + 'Lá longe esperam dois títulos: **Herói Verdadeiro** e **Lorde Demônio Verdadeiro**.')]),
  ('habilidades', 'Habilidades', 'Use até virar parte de você', 'minecraft:enchanted_book', 2, -1, (0, 0), ['ep'], [
    T('De onde vêm', '**Resistências:** apanhando.' + N + '**Comuns e Extras:** usando o corpo, lutando e estudando.' + N + '**Intrínsecas:** da raça.' + N + '**Únicas:** raras. Uma vem no nascimento; as outras são conquista ou muita sorte.'),
    T('Aprender é de graça', 'Aprender uma habilidade **não gasta nada**: nem magículas, nem aura, nem energia da alma.' + N + '**Usar** continua custando. E algumas ainda pedem um mínimo de magículas para serem suas.'),
    T('Maestria', 'Toda habilidade tem uma barra. Quanto mais usa, mais enche, e cheia ela melhora.' + N + 'Coloque as preferidas em **Z**, **X** e **C** pelo painel **K**.' + N + 'Algumas únicas mudam o jogo: ' + ir('Grande Sábio', 'mana/sabia') + ', ' + ir('Adaptabilidade', 'mana/adaptabilidade') + ' e ' + ir('Domador das Sombras', 'mana/sombras') + '.'),
    T('A Dádiva do Mundo', 'As missões de **Marco** (**L**) podem dar uma **Dádiva do Mundo**: um Livro de Estudo com uma habilidade dentro.' + N + 'Costuma ser comum ou extra. Com sorte, vem um **Grimório do Destino**.'),
    I('soberania:grimorio_do_destino', 'Grimório do Destino', 'Segure o **botão direito**: os nomes passam, e o último fica com você. É sempre uma habilidade **única** que você ainda não tem.'),
    T('Onde achar um', '**Vinte missões** dão um Grimório, da Era I à Era IV: fins de Era, chefes fortes e o fim de capítulos grandes. É um por pessoa em cada.' + N + 'Já fez alguma delas? O seu espera na missão: abra o **L** e resgate.' + N + 'Domador das Sombras e Adaptabilidade ficam fora do sorteio.')]),
  ('sabia', 'A Grande Sábia', 'A voz na sua cabeça', 'minecraft:amethyst_shard', 4, -1, (0, 0), ['habilidades'], [
    T('Quem é ela', 'Quem tem a única **Grande Sábio** ganha uma conselheira. Ela anuncia cada habilidade nova e lê as criaturas para você.' + N + '**Y** abre o console dela.\\\n**Shift + Y** lê quem está em volta.'),
    T('Fale com ela', 'Segure a tecla **\'** e diga uma frase. No teclado brasileiro, é a tecla do **~**.' + N + 'Ela só entende as **frases exatas** da lista. A lista completa está no guia do pack.')]),
  ('adaptabilidade', 'Adaptabilidade', 'A Roda do Dharma', 'minecraft:clock', 0, -3, (1, 0), ['habilidades'], [
    T('A roda', 'Quem tem a única **Adaptabilidade** carrega a **Roda do Dharma** sobre a cabeça. Os outros também a veem. Com a habilidade desligada, ela fica apagada.' + N + 'O ' + ir('Imperador Nero', 'capital/cidadela') + ' tem uma igual.'),
    T('Cada golpe ensina', 'Com ela ligada, cada tipo de ataque é aprendido **separado**.' + N + 'A cada golpe repetido a roda gira: o próximo machuca **25 por cento menos**, e um pouco da vida volta.' + N + 'No **quarto giro**, aquele ataque não fere mais.' + N + '**Chefes e jogadores** pedem **oito giros**, e a roda nunca anula o golpe deles: no fim, sobra **um quarto**.'),
    T('Até a lava', 'Lava, fogo, afogamento, frio, fome e veneno não matam antes de a roda terminar.' + N + 'Com menos de **metade da vida**, ela gira em dobro.' + N + 'Queda grande, explosão e raio ainda matam de uma vez. Não se empolgue.'),
    T('Para atacar também', 'Contra quem resiste aos seus golpes, cada giro fura mais **um quarto** da defesa.' + N + 'E a tecla da habilidade? Ela invoca a **Lâmina de Extermínio**.'),
    T('O lugar também ensina', 'Fique nele, e a roda gira. Adaptado, você:\n\n- nada bem mais rápido e respira na água\n- anda dentro da lava\n- pisa na neve fofa e passa pela teia\n- enxerga no escuro\n\nCaiu no **vazio**? Você voa por 30 segundos. Ache chão firme.'),
    T('O que você mata é seu', 'Com ela ligada, cada espécie que você mata entrega, **uma vez**, parte da vida, da magícula e da força:\n\n- comum: 10 por cento\n- forte: 40 por cento\n- chefe: 75 por cento\n\n**Dominada**, ela leva dois terços a mais (um chefe dá 125), e vale caçar de novo.' + N + 'Vêm junto 75 por cento das habilidades, ou todas. Únicas e magias, nunca.'),
    T('O que cabe em você', 'O seu corpo só aguenta parte do que absorveu. No começo, até **60 de vida** a mais. No topo da evolução, até **1.000**.' + N + 'O resto não se perde: fica **guardado** e se solta quando o seu próprio EP cresce.' + N + 'Barreira, esquiva e pressa ao conjurar não são tomadas.'),
    T('Ela não esquece', 'O que a roda aprendeu fica, sem prazo e sem limite. Só a **morte** apaga.' + N + 'O que você **absorveu**, nem a morte tira.' + N + 'Para ver a sua lista: **/soberania adaptabilidade**.')]),
  ('sombras', 'Domador das Sombras', 'Quem você mata fica seu', 'minecraft:wither_skeleton_skull', 2, -3, (1, 0), ['habilidades'], [
    T('A Legião', 'Habilidade única, do sorteio de quem reencarna.' + N + 'Toda criatura que **você ou as suas sombras** matam, de qualquer mod, deixa a sombra na sua coleção. De cada tipo fica a **mais forte**.' + N + 'Ficam de fora o Dragão do Fim, moradores, cidadãos, clones e invocações.'),
    T('Escolher', '**Agachado**, aperte a tecla da habilidade. Abre a **Legião das Sombras**: clique num espaço, em cima, e depois na criatura. Pode repetir a mesma.' + N + 'Os números do teclado escolhem o espaço. O botão direito só mostra a ficha.'),
    T('Invocar', '**Em pé**, a mesma tecla faz o que o modo diz:\n\n- invocar todas\n- invocar a escolhida\n- recolher\n\n**Alt** troca o modo. Cada invocação gasta magículas, e criatura forte custa mais. Mantê-las em campo não custa nada.'),
    T('Espaços', '**5** no começo\\\n**7** com a habilidade dominada\\\n**10** depois de despertar como Herói ou Lorde Demônio' + N + 'Só cabe **um chefe** por vez.' + N + 'Invocar e lutar com elas dá maestria, e a maestria deixa todas até **uma vez e meia** mais fortes.')]),
  ('sombras_luta', 'Sombras na luta', 'Escudo, amigos e espera', 'minecraft:bone_block', 4, -3, (0, 0), ['sombras'], [
    T('Quem elas atacam', 'Quem **você** ataca, e quem ataca você ou elas. Elas correm atrás e, a mais de **100 blocos** de você, reaparecem ao seu lado.' + N + 'Nunca ferem você, a sua equipe e os aliados dela, o seu grupo da guilda, a gente das colônias que conhecem você, nem os bichos, súditos e sombras deles. Nem por engano.'),
    T('Elas defendem o grupo', 'Alguém feriu um amigo seu a até **32 blocos** de você? Elas vão atrás. Vale para a sua equipe do FTB e para o seu grupo da guilda.' + N + '**Você vem primeiro:** se atacarem os dois, elas cuidam de quem atacou você.' + N + 'Briga que o amigo começa é dele: elas só entram se ele apanhar.'),
    T('Elas não atrapalham', 'Você, os amigos e as outras sombras **passam por dentro** delas. Dá para bater, minerar e pôr bloco através delas.' + N + 'Quer mirar na sombra? **Agache**.' + N + 'Para o inimigo, continuam sólidas.'),
    T('O escudo', '**Metade** do dano que você sofre é dividida entre as sombras dos espaços, em campo ou não. Você sente a outra metade.' + N + 'Por isso vale encher os espaços, mesmo com criatura simples.'),
    T('Quando uma cai', '**Em combate:** volta em 1 a 10 minutos, conforme a vida dela.' + N + '**Pelo seu dano, no escudo:** ela **e o espaço** ficam presos por uma hora ou mais, até três.' + N + 'Esse tempo só corre com você no jogo.'),
    T('A barra do lado', 'No meio da borda direita ficam as sombras: vida, quem caiu e quanto falta. Quando nada acontece, ela se recolhe sozinha.' + N + 'Sombras não quebram blocos e não deixam item nem experiência. Elas voltam se você sair, morrer ou trocar de dimensão.'),
    T('Espada não fere amigo', 'Entre pessoas da mesma equipe do FTB, ou do mesmo grupo da guilda, golpe direto **não fere nem empurra**, com qualquer arma.' + N + 'É só para golpe direto: **flecha ainda fere**, então cuidado com a mira.' + N + 'Quem é de fora leva o golpe inteiro.')]),
  ('feiticos', 'Feitiços', 'Três jeitos de fazer magia', 'ars_nouveau:novice_spell_book', 2, 1, (0, 0), ['ep'], [
    T('Escolha o seu', '**Ars Nouveau:** você monta o feitiço com peças, como uma frase. *Projétil + Dano* já mata zumbi.' + N + '**Iron\'s Spells:** feitiços prontos em pergaminhos e grimórios. Ache em masmorras e lance com **G**.' + N + '**Occultism:** desenhe um círculo com giz e chame espíritos para trabalhar.'),
    I('ars_nouveau:novice_spell_book', 'Livro de Novato', 'O começo do Ars. As peças novas se aprendem na Mesa do Escriba. Abra o livro com **O**.')]),
  ('antigas', 'Artes antigas', 'Rituais, bruxaria e estrelas', 'hexerei:mixing_cauldron', 4, 1, (0, 1), ['feiticos'], [
    T('Para quem quer mais', '**Hexerei:** caldeirão, ervas e uma vassoura que voa.' + N + '**Nature\'s Aura:** a força do próprio terreno. Gaste demais e a terra sente.' + N + '**Astral Sorcery:** magia feita de noite, com a luz das constelações.'),
    T('As mais escuras', '**EvilCraft:** poder tirado de sangue.' + N + '**Forbidden Arcanus:** a forja de Hefesto e as almas.' + N + '**Mahou Tsukai:** círculos, espadas projetadas e olhos místicos.' + N + 'O manual de cada uma está no **Tomo dos Guias**.')]),
 ]),
 ('companheiros', 'Companheiros', 'minecraft:bone', 'mundo', [
  ('bichos', 'Sete companheiros', 'Quem anda com você', 'minecraft:bone', 0, 0, (1, 1), [], [
    T('Quem são', '**Montarias:** Lycanroc, Arcanine e Ninetales.' + N + '**Companhia:** Espeon, Umbreon e Litten.' + N + '**O guardião:** Okami. Esse não se conquista com petisco: ele é um ' + ir('chefe do Aether', 'companheiros/okami') + '.' + N + 'Todos lutam ao seu lado. Veja ' + ir('Ao seu lado', 'companheiros/lutar') + '.'),
    T('Outros bichos', 'Companheiro não é súdito: ele não trabalha na colônia nem precisa de nome mágico.' + N + 'Quer quem trabalhe? Veja ' + ir('Vassalos', 'reino/vassalos') + '. Quer quem voe? Veja ' + ir('Dragões', 'mundo/dragoes') + '.')]),
  ('onde', 'Onde encontrar', 'Não é em qualquer esquina', 'minecraft:filled_map', -2, 0, (0, 1), ['bichos'], [
    T('Onde cada um vive', NASCIMENTO),
    T('Como procurar', 'Eles vivem soltos no **mundo normal**. Explore a superfície do bioma certo, e a cada 15 a 30 minutos de caminhada um aparece por perto. O primeiro vem em uns 5.' + N + 'Ele chama, um aviso diz de que lado está e ele **vem até você**. Espere parado, com a comida certa na mão.' + N + 'A **Bússola da Natureza** acha o bioma.')]),
  ('domar', 'Domar', 'Comida e paciência', 'minecraft:cooked_beef', 2, 0, (0, 0), ['bichos'], [
    T('O jeito', 'Chegue perto e clique nele com a comida certa. Cada tentativa **gasta uma**. Coração quer dizer sim; fumaça, tente de novo.' + N + '**Carne ou osso:** Lycanroc, Arcanine, Ninetales e Umbreon.' + N + '**Peixe:** Espeon e Litten.'),
    T('A chance', 'Em cada tentativa:' + N + '**1 em 3:** Lycanroc, Ninetales, Espeon, Umbreon e Litten\\\n**1 em 4:** Arcanine' + N + 'Leve umas dez comidas e não vai faltar. Aceitou, ele senta e espera a sua ordem.' + N + 'O Okami tem ' + ir('outro caminho', 'companheiros/okami_amigo') + '.')]),
  ('cuidar', 'Cuidar', 'Sentar, curar e filhotes', 'minecraft:red_dye', 4, 0, (0, 1), ['domar'], [
    T('Todo dia', '**Clique** com a mão vazia: senta ou levanta. Sentado, ele não sai do lugar.' + N + '**Comida** cura quem está ferido.' + N + '**Corante** muda a cor da coleira.'),
    T('Filhotes', 'Dê comida a dois da **mesma espécie**, domados e com a vida cheia. O filhote nasce seu e herda a coleira.')]),
  ('lutar', 'Ao seu lado', 'Eles brigam por você', 'minecraft:iron_sword', -2, -2, (1, 0), ['bichos'], [
    T('Na briga', 'Domado, ele fica bem mais forte: defende você e ataca quem você ataca, até com você montado.' + N + 'Nunca toca em aldeão, colono nem nos seus aliados.' + N + '**Sentado, ele não luta.**'),
    T('O golpe de cada um', '**Lycanroc:** pedras que saem do chão\\\n**Arcanine:** sopro de fogo\\\n**Ninetales:** nove chamas azuis\\\n**Espeon:** raio que ignora armadura\\\n**Umbreon:** luar que cura vocês dois\\\n**Litten:** bola de brasa\\\n**Okami:** espadas de luz e escudo'),
    T('Desmaia, não morre', 'Sem forças, ele **desmaia por 2 minutos** e se levanta sozinho. O Okami também. Comida cura.' + N + 'Só o vazio, ou você mesmo batendo **agachado**, pode matá-lo.'),
    T('Cresce com EP', 'Caçando, ele junta **EP**. Cada vez que o EP dobra, vida e dano sobem 10 por cento, até o dobro da força de quando foi domado.' + N + 'Matar outros companheiros não rende nada.')]),
  ('montaria', 'Montar', 'Uma sela e pronto', 'minecraft:saddle', 0, -2, (0, 0), ['bichos'], [
    I('minecraft:saddle', 'A sela', 'Clique com ela num adulto seu. Depois, **botão direito monta** e **agachado, ele senta**. A **tesoura** tira a sela e devolve.'),
    T('Na estrada', 'Só o dono guia. **Segure o pulo** e solte para saltar.' + N + 'Os três sobem um bloco sem pular, sofrem metade do dano de queda e nadam com a cabeça para fora.' + N + 'Compare: ' + ir('Lycanroc', 'companheiros/lycanroc') + ', ' + ir('Arcanine', 'companheiros/arcanine') + ' e ' + ir('Ninetales', 'companheiros/ninetales') + '.')]),
  ('lycanroc', 'Lycanroc', 'O que salta mais alto', 'minecraft:rabbit_foot', 2, -2, (0, 0), ['montaria'], [
    E('soberania_companheiros:lycanroc', 'Lycanroc', 'O melhor salto dos três. Domado, 160 de vida. Come **carne ou osso**; aceita 1 vez em 3.', .6)]),
  ('arcanine', 'Arcanine', 'O mais resistente', 'minecraft:blaze_powder', 4, -2, (0, 0), ['lycanroc'], [
    E('soberania_companheiros:arcanine', 'Arcanine', 'O mais duro na queda: domado, 220 de vida. Come **carne ou osso**; aceita 1 vez em 4.', .5)]),
  ('ninetales', 'Ninetales', 'O mais rápido', 'minecraft:feather', 6, -2, (0, 0), ['arcanine'], [
    E('soberania_companheiros:ninetales', 'Ninetales', 'Ninguém corre mais. Domado, 140 de vida. Come **carne ou osso**; aceita 1 vez em 3.', .42)]),
  ('espeon', 'Espeon', 'Gosta de peixe', 'minecraft:cod', 0, 2, (0, 0), ['bichos'], [
    E('soberania_companheiros:espeon', 'Espeon', 'Companhia tranquila, de pelo lilás. Domado, 100 de vida. Come **peixe**; aceita 1 vez em 3.', .65)]),
  ('umbreon', 'Umbreon', 'Brilha no escuro', 'minecraft:glowstone_dust', 2, 2, (0, 0), ['espeon'], [
    E('soberania_companheiros:umbreon', 'Umbreon', 'Os anéis dele brilham à noite. Domado, 130 de vida. Come **carne ou osso**; aceita 1 vez em 3.', .65)]),
  ('litten', 'Litten', 'Pequeno e esquentado', 'minecraft:fire_charge', 4, 2, (0, 0), ['umbreon'], [
    E('soberania_companheiros:litten', 'Litten', 'Um gato de fogo que não queima a casa. Domado, 100 de vida. Come **peixe**; aceita 1 vez em 3.', .62)]),
  ('okami', 'Okami', 'O chefe do Aether', 'minecraft:sunflower', -2, 2, (1, 1), ['bichos'], [
    E('soberania_companheiros:okami', 'Okami', 'O lobo do disco de fogo. É um **chefe**: só quem o vence pode ficar com ele.', .5),
    T('Prepare-se', 'É uma luta **difícil de verdade**: vá com a sua melhor arma e a sua melhor armadura.' + N + 'Leve comida, poções e amigos. Conte com cinco a dez minutos.' + N + 'O caminho até lá está em ' + ir('Outros mundos', 'mundo/dimensoes') + ': portal de pedra luminosa e um balde de água.'),
    T('O templo', OKAMI_TEMPLO),
    T('O altar', OKAMI_ALTAR),
    T('A luta', OKAMI_LUTA),
    T('A vitória', 'Cada golpe tira uma parte da sua vida que **armadura nenhuma segura**: desviar vale mais que aguentar.' + N + 'De fora da arena ninguém fere o Okami, e nela não se constrói durante a luta.' + N + 'Ele não morre, se rende. Cada um que lutou ganha uma **Brasa do Sol** e muita experiência.')]),
  ('okami_amigo', 'Domesticar o Okami', 'Depois da vitória', 'minecraft:golden_apple', -2, 4, (1, 0), ['okami'], [
    T('Só para quem venceu', 'Osso não resolve. O Okami só aceita **quem o derrotou**.' + N + OKAMI_DOMAR),
    T('O guardião', 'Domado, ele luta por você: atira **espadas de luz** em quem ataca você e abre um **escudo** na hora do golpe.' + N + 'Não fere você, a sua equipe nem os bichos dela. **Sentado, ele não protege.**' + N + 'Coleira, cura e ordens são como as dos ' + ir('outros', 'companheiros/cuidar') + '.')]),
 ]),
 ('mundo', 'Mundo', 'explorerscompass:explorerscompass', 'mundo', [
  ('explorar', 'Sair de casa', 'Bússolas, ruínas e mapas', 'explorerscompass:explorerscompass', 0, 0, (1, 1), [], [
    F('noite', 'Volte antes de escurecer. Ou não volte.'),
    T('Para onde ir', '**Bússola do Explorador:** aponta para qualquer estrutura.' + N + '**Bússola da Natureza:** aponta para qualquer bioma.' + N + 'Ative todo Obelisco que encontrar: não custa nada e vira atalho para casa.')]),
  ('dimensoes', 'Outros mundos', 'Portais que valem a viagem', 'minecraft:ender_eye', 2, -1, (0, 0), ['explorar'], [
    T('Crepúsculo', 'Cave uma poça de 2 por 2, encha de água, cerque de flores e jogue um **diamante** dentro. Afaste-se do raio.' + N + 'Do outro lado, uma floresta sem sol com chefes em sequência: um abre o caminho do próximo.'),
    T('Nether e Fim', 'Os dois foram refeitos: fortalezas maiores e uma ilha do dragão com mais surpresas.' + N + 'Vá com EP de sobra. Os moradores de lá também têm o deles.'),
    T('Lá em cima, lá embaixo', '**Aether:** um portal de pedra luminosa aceso com um **balde de água**. Ilhas no céu e masmorras de bronze, prata e ouro.' + N + '**Undergarden:** um portal de tijolos de pedra aceso com o **Catalisador**. Um jardim escuro debaixo de tudo.'),
    T('Os estranhos', '**Bumblezone:** jogue uma pérola do ender numa colmeia. Sim, é o mundo das abelhas. Seja educado.' + N + '**Outro Lado:** depois do Guardião, nas cidades antigas.' + N + '**Eternal Starlight:** uma noite que nunca acaba, cheia de chefes.')]),
  ('masmorras', 'Masmorras', 'Onde está o tesouro', 'minecraft:mossy_cobblestone', -2, 0, (1, 0), ['explorar'], [
    T('Lugares novos', '**O Castelo Perdido:** colossal e raro\\\n**Torre de Babel:** uma espiral de 30 andares\\\n**Sete Mares:** navios enormes no oceano\\\n**Covis de chefe:** do deserto ao fundo do mar' + N + 'Nas masmorras grandes, o que sai de gerador tem mais vida e bate mais forte.'),
    T('Chefes novos', '**Mundo normal:** verme do deserto, yeti, dragão infernal, kraken, Lich da Noite e Flor do Vazio\\\n**Nether:** cavaleiro do submundo e Manopla do Nether\\\n**Fim:** Obsidilito' + N + 'São para grupo, ou para quem já ficou forte. Meça o ' + ir('EP', 'mana/ep') + ' antes.'),
    T('Baús melhores', 'Quanto mais difícil o lugar, melhor o baú. Cidade antiga, Fim, torre de mago e chefe guardam o mais raro.' + N + 'Cada lugar segue o seu **tema**: magia em torre, máquina em oficina, minério em mina.' + N + 'Carne podre, semente comum e outros lixos **não aparecem mais**.')]),
  ('chefes', 'Chefes', 'Quando se achar forte', 'minecraft:wither_skeleton_skull', 2, 1, (0, 0), ['explorar'], [
    T('Meça antes', 'Aqui os chefes dos outros mods também têm **EP** e rendem poder de verdade ao cair.' + N + 'O **Cataclysm** traz os maiores. Os outros estão em ' + ir('Masmorras', 'mundo/masmorras') + '.' + N + 'Viu terra queimada ou congelada? É ninho de ' + ir('dragão', 'mundo/dragoes') + '.' + N + 'Leve súditos fortes: eles lutam ao seu lado.'),
    T('O chefe da casa', 'O Aether guarda um chefe que só existe aqui: o ' + ir('Okami', 'companheiros/okami') + ', num templo só dele. Quem vence pode levá-lo para casa.')]),
  ('dragoes', 'Dragões', 'Duas famílias bem diferentes', 'bookofdragons:book_of_dragons', 4, 1, (0, 0), ['chefes'], [
    T('Feras de guerra', 'As do **Ice and Fire** são enormes e agressivas. As selvagens **quebram blocos**; a domada, não.' + N + 'Elas nascem de ovo. Para ter uma, você cria desde pequena.'),
    T('Companheiros', 'Os do **Book of Dragons** se conquistam por confiança: guarde a arma, tire a armadura e atenda ao que ele pede.' + N + 'Não queimam nem quebram o mapa. As espécies chegam aos poucos, conforme os dias passam.' + N + 'O capítulo **Dragões** das missões (**L**) mostra o caminho.'),
    T('A Fúria da Noite', 'Ronda a partir do **dia 5** do mundo, de noite, em região fria e alta. São no máximo duas no mundo inteiro.'),
    T('Em casa', 'Dragão **não jura vassalagem**, mas os guardas da colônia deixam em paz o dragão domado de quem é da casa.' + N + '**No voo:** o sopro é o botão esquerdo; a seta para cima é a segunda habilidade; a da direita agarra; a de baixo, duas vezes, desmonta.')]),
  ('regras', 'O que mudou no mundo', 'Monstros, metais e cópias', 'minecraft:spawner', 0, 2, (0, 1), ['explorar'], [
    T('Todo mundo tem EP', 'As criaturas de **todos os mods** têm EP, e não só as do Tensura. Dá para medir qualquer uma antes de brigar.' + N + 'Chefe e monstro do Tensura **não podem** ser copiados, capturados nem postos em gerador. Gente de colônia também não.'),
    T('Um metal só', 'Metal repetido virou um só: o aço, o estanho e a prata de um mod servem em todos.' + N + 'Máquina que copia item não tem receita aqui. O que é raro continua raro.' + N + 'Veja a lista em ' + ir('Receitas trocadas', 'coroa/receitas') + '.')]),
 ]),
 ('coroa', 'A Coroa', 'soberania:coracao_do_reino', 'coroa', [
  ('diferente', 'O que só tem aqui', 'Por que não é só mais um pack', 'minecraft:nether_star', 0, 0, (1, 1), [], [
    T('Tudo se encaixa', '**Você nasce monstro**, ou humano, elfo, slime, e evolui.' + N + '**Seu monstro vira cidadão**, com nome, rosto e emprego.' + N + '**A colônia abastece as máquinas e a magia**, e elas devolvem o favor.' + N + '**Todo inimigo tem EP**, de um coelho a um chefe.'),
    T('Receitas trocadas', 'Algumas receitas pedem peças de outro pilar. Quem só faz máquina uma hora precisa de um mago, e o contrário também.' + N + 'O item avisa: *Soberania: receita alterada*. Na dúvida, passe o mouse e aperte **R**.' + N + 'A lista está em ' + ir('Receitas trocadas', 'coroa/receitas') + '.')]),
  ('receitas', 'Receitas trocadas', 'O que pede peça de outro pilar', 'minecraft:crafting_table', 0, -2, (0, 0), ['diferente'], [
    T('Peça de Mestre', 'Entra na primeira máquina de cada família:\n\n- Mão de Latão e Canhão de Esquemas\n- Infusor Metalúrgico e Bancada do Engenheiro\n- Fundidora de Ligas e Câmara de Dissolução\n- Bigorna Arcana, Controlador de Gavetas\n- Quartel e Academia de Combate'),
    T('Sigilo Arcano', '- Livro de Mago, do Ars\n- Forja de Pergaminhos\n- Tigela Ritualística Dourada\n- Terminal de Criação e Placa de Teleporte\n- Teleportador do Mekanism\n- Infusor de Sangue e Orbe Energizante\n- Mesa de Vínculo\n- a vassoura de salgueiro'),
    T('Coração do Reino', '- Controladores do ME e do Refined Storage\n- Mineradora Digital e Quarry Plus\n- reatores de fusão\n- Livro de Arquimago\n- tudo de ' + ir('Recurso sem fim', 'ferro/sem_fim') + '\n- a maior sala do Compact Machines\n\nVeja ' + ir('como fazer', 'coroa/coracao') + '.'),
    T('Cristal Mágico', '**Baixa qualidade:** Prensa Mecânica, Câmara de Imbuição, caldeirão do Hexerei e mesa de inscrição.' + N + '**Média qualidade:** Reconstrutor Atômico, Alternador e Altar místico.' + N + 'O cristal sai de ' + ir('monstro com EP', 'mana/ep') + '.'),
    T('Na colônia', '**Torre de Guarda e Ferreiro:** liga de andesito\\\n**Mecânico:** engrenagem\\\n**Armazém:** gaveta\\\n**Universidade:** Gema de Fonte\\\n**Alquimista:** Grama Hipokute' + N + 'Sem receita: replicadores de item e a Advanced Quarry.')]),
  ('coracao', 'Coração do Reino', 'O encontro dos quatro pilares', 'soberania:coracao_do_reino', 2, -1, (1, 0), ['diferente'], [
    I('soberania:coracao_do_reino', 'Coração do Reino', 'Junta o Ferreiro, o Feiticeiro e o cristal de um monstro com **9.000 EP** ou mais.'),
    T('O que ele abre', 'É a melhor meta de longo prazo: pede colônia, máquina, magia e força. Com ele você faz:\n\n- Controlador ME\n- Mineradora Digital\n- Reator de Fusão\n- Livro de Arquimago\n- tudo que está em [Recurso sem fim](entry://soberania:livro/ferro/sem_fim)')]),
  ('coroa', 'Coroa de Ferro e Mana', 'O fim da estrada', 'soberania:coroa_de_ferro_e_mana', 4, -1, (1, 1), ['coracao'], [
    I('soberania:coroa_de_ferro_e_mana', 'A Coroa', 'A peça final do pack. **Não dá poder nenhum**: ela só prova que você passou por tudo.'),
    I('soberania:regalia_do_reino', 'As Regalias', 'São quatro tipos: do **Reino**, de **Ferro**, de **Mana** e dos **Mundos**. Três de cada. Só saem do capítulo **A Coroa**, nas missões (**L**).'),
    T('Montar', 'Junte as doze Regalias, um ' + ir('Coração do Reino', 'coroa/coracao') + ', Magisteel Puro e blocos de ouro.' + N + 'A receita é grande demais para a bancada: use os **Fabricadores Mecânicos** do Create.')]),
  ('metais', 'Metais do reino', 'Três veios, três níveis', 'soberania:lingote_de_stiflerita', 4, 1, (1, 1), ['coracao'], [
    T('Onde estão', '**Stiflerita:** ardósia, no fundo do mundo\\\n**Velarita:** pedra do Nether\\\n**Soberânio:** ilhas de fora do Fim' + N + 'A Stiflerita pede picareta de netherita. Cada um dos outros só cede à picareta do **metal anterior**.' + N + 'Aparecem também em mundo antigo.'),
    I('soberania:decreto_de_stiflerita', 'Decreto Imperial', 'É o molde da mesa de ferraria: um por peça. Leva Coração do Reino, Peça de Mestre, Sigilo Arcano e o metal. Cada receita faz dois.'),
    T('Subir de nível', 'Na mesa de ferraria: **decreto + peça + lingote**.' + N + 'A netherita vira Stiflerita, que vira Velarita, que vira Soberânio. Ninguém pula degrau.' + N + 'Nada disso se gasta, e **cada nível soma os poderes do anterior**.'),
    I('ironfurnaces:allthemodium_furnace', 'Fornalhas', 'A **carvão**, fundem de uma vez:\n\n- Stiflerita: 16 itens\n- Velarita: 32\n- Soberânio: 64\n\nA primeira faz uma pilha em **1 segundo**; a última, na hora.'),
    T('Energia, se quiser', 'Com o **aprimoramento de Fábrica**, a fornalha usa energia e abre seis filas.' + N + 'Com o de **Gerador**, ela para de fundir e **produz** energia.' + N + 'A **Melhoria de fornalha** troca a antiga no lugar, sem desmontar a sala.')]),
  ('metais_armadura', 'Armaduras dos metais', 'Vista o conjunto inteiro', 'soberania:peitoral_de_velarita', 6, 0, (1, 0), ['metais'], [
    T('Como funciona', 'Os poderes pedem as **quatro peças**.' + N + 'Lutar enche um **medidor**. Cheio, ele solta o poder do metal que você veste.' + N + 'Nada disso fere amigo, companheiro, sombra ou morador. Chefe não é arremessado nem se ajoelha.'),
    T('Stiflerita, a máquina', 'Imune a fogo e lava. Ninguém empurra você, e quem bate de perto pega fogo.' + N + '**Caldeira:** 10 segundos de mais força e velocidade.' + N + '**Pistões:** correndo, você atropela. Queda não machuca e solta uma onda de choque.'),
    T('Velarita, a magia', 'Respira na água e vê no escuro.' + N + '**Ressonância:** 10 segundos de magia mais forte por metade do custo, e cristais que atiram.' + N + '**Escudo de cristal:** segura um golpe a cada 20 segundos.' + N + '**Passo de cristal (Shift + V):** teleporte curto; o cristal que fica explode.'),
    T('Soberânio, a coroa', '**Voo**, e amigos por perto mais fortes.' + N + '**Coroação:** 15 segundos de mais dano e resistência. Inimigo comum se ajoelha.' + N + '**Decreto Eterno:** a cada 10 minutos, um golpe fatal vira metade da vida e uma explosão de luz.')]),
  ('metais_ferramentas', 'Ferramentas e Paxel', 'O quarto golpe é diferente', 'soberania:paxel_de_soberanio', 6, 2, (0, 0), ['metais'], [
    T('Ferramentas', '**Stiflerita:** o minério já sai em lingote, e ela acelera enquanto você não para.' + N + '**Velarita:** quebra 3 por 3, puxa o que cai e faz brilhar o minério igual por perto.' + N + '**Soberânio:** 5 por 5 e o dobro de experiência.' + N + '**Agache e clique com o direito** para trocar o modo.'),
    T('Espadas', 'Conte os golpes: **o quarto** é especial.' + N + '**Stiflerita:** incendeia; o quarto esmaga e arremessa.' + N + '**Velarita:** estilhaços; o quarto prende o alvo por 2 segundos.' + N + '**Soberânio:** o quarto chama uma espada de luz do céu. Golpeie o ar para lançar um corte de luz.'),
    I('soberania:paxel_de_stiflerita', 'Paxel', 'Picareta, machado e pá numa só. Junte as três do **mesmo metal** com um lingote. Os encantamentos vão junto.'),
    I('soberania:cetro_da_coroa', 'Cetro da Coroa', 'As cinco ferramentas de Soberânio numa só, com todos os poderes. Monta-se nos Fabricadores Mecânicos do Create.')]),
  ('ideias', 'Cardápio de ideias', 'Para quando bater o tédio', 'minecraft:cake', 2, 1, (0, 0), ['diferente'], [
    T('Uma noite', '- achar um Obelisco novo\n- montar um feitiço e testar num zumbi\n- domar a Roda d\'Água\n- nomear um lobo e levar para caçar\n- limpar uma masmorra\n- ler o painel **K** inteiro'),
    T('Um fim de semana', '- colônia com dez cidadãos\n- três vassalos de raças diferentes\n- minério dobrando sozinho\n- primeiro chefe da Floresta do Crepúsculo\n- evoluir de raça\n- uma rede de Obeliscos\n- voar de vassoura'),
    T('Uma vida inteira', '- Prefeitura no nível 5\n- Coração do Reino\n- virar Herói ou Lorde Demônio\n- reator de fusão ligado\n- grimório de Arquimago\n- pisar em Marte\n- criar um dragão\n- um castelo que assuste quem chega\n- e, claro, a coroa')]),
 ]),
]
def conferir():
    """Ninguém em cima de ninguém, e nenhum link nem pai que não exista."""
    tem = {f'{c[0]}/{e[0]}' for c in LIVRO for e in c[4]}; erros = []
    for cid, _, _, _, entradas in LIVRO:
        for i, a in enumerate(entradas):
            erros += [f'{cid}: {a[0]} em cima de {b[0]}' for b in entradas[:i] if abs(a[4] - b[4]) < 2 and abs(a[5] - b[5]) < 2]
            erros += [f'{cid}/{a[0]}: pai {z}' for z in a[7] if f'{cid}/{z}' not in tem]
            erros += [f'{cid}/{a[0]}: link {d}' for d in re.findall(r'entry://soberania:livro/([a-z_/]+)', str(a[8])) if d not in tem]
    if erros: raise SystemExit('ERRO no livro:\n' + '\n'.join(erros))
conferir()
lang, usados = {}, set()
def grava(cam, obj): os.makedirs(os.path.dirname(D + cam), exist_ok=True); json.dump(obj, open(D + cam, 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, indent=1)
def tx(chave, valor):
    if not valor: return ''
    assert '%' not in valor, valor
    k = 'livro.soberania.' + chave; lang[k] = valor; return k
if os.path.isdir(D): shutil.rmtree(D)
g = lambda n: f'soberania:textures/gui/livro/{n}.png'
quadro = lambda t: {'texture': 'modonomicon:textures/gui/book_frame_%s_overlay.png' % t, 'frame_width': 0, 'frame_height': 0, 'frame_x_offset': 0, 'frame_y_offset': 0, 'texture_width': 256, 'texture_height': 256}
grava('book.json', {'name': tx('nome', 'Livro da Soberania'), 'tooltip': '', 'generate_book_item': False, 'custom_book_item': 'soberania:livro_da_soberania', 'model': 'modonomicon:modonomicon_purple', 'display_mode': 'node', 'page_display_mode': 'double_page',
    'auto_add_read_conditions': False, 'book_text_offset_x': 2, 'book_text_offset_width': -5, 'allow_open_book_with_invalid_links': True, 'default_title_color': 0x5A2E10, 'default_text_color': 0x2A1C3C, 'book_content_texture': g('conteudo'), 'book_overview_texture': g('marcadores'), 'frame_texture': g('quadro'), 'crafting_texture': g('receitas'),
    **{t + '_frame_overlay': quadro(t) for t in ('top', 'bottom', 'left', 'right')}})
paginas = 0
for n, (cid, cnome, cic, fundo, entradas) in enumerate(LIVRO):
    camadas = [{'background': g('fundo_' + fundo), 'speed': .35}, {'background': g('fagulhas_longe'), 'speed': .7}, {'background': g('fagulhas_perto'), 'speed': 1.4}]
    grava(f'categories/{cid}.json', {'name': tx(f'{cid}.nome', cnome), 'icon': {'item': cic}, 'sort_number': n, 'display_mode': 'node', 'background': g('fundo_' + fundo), 'background_width': 512, 'background_height': 512, 'max_scroll_x': 512, 'max_scroll_y': 512, 'background_parallax_layers': camadas, 'entry_textures': g('nos'), 'show_category_button': True, **({'entry_to_open': 'comeco/bem_vindo', 'open_entry_to_open_only_once': True} if cid == 'comeco' else {})})
    for o, (eid, enome, desc, ic, x, y, forma, pais, pags) in enumerate(entradas):
        saida = []
        for p, pag in enumerate(pags):
            q = dict(pag); q['type'] = 'modonomicon:' + q['type']; b = f'{cid}.{eid}.{p}'; paginas += 1
            for campo in ('title', 'text', 'name'):
                if campo in q: q[campo] = tx(f'{b}.{campo}', q[campo])
            saida.append(q)
        grava(f'entries/{cid}/{eid}.json', {'category': cid, 'name': tx(f'{cid}.{eid}.nome', enome), 'description': tx(f'{cid}.{eid}.desc', desc), 'icon': {'item': ic}, 'x': x - 1, 'y': y, 'background_u_index': forma[1] ^ 1, 'background_v_index': forma[0], 'sort_number': o,
            'hide_while_locked': False, 'pages': saida, 'parents': [{'entry': f'{cid}/{z}', 'draw_arrow': True, 'line_enabled': True, 'line_reversed': False} for z in pais]})
for arq in ('pt_br', 'en_us'):   # o pack é brasileiro: em inglês o livro continua em português, em vez de mostrar chaves cruas
    j = json.load(open(L + arq + '.json', encoding='utf-8')); j = {k: v for k, v in j.items() if not k.startswith('livro.soberania.')}; j.update(lang)
    json.dump(j, open(L + arq + '.json', 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, indent=2); open(L + arq + '.json', 'a', newline='\n').write('\n')
longas = {k: len(v) for k, v in lang.items() if k.endswith('.text') and len(v) > 400}
print('capítulos', len(LIVRO), '· entradas', sum(len(c[4]) for c in LIVRO), '· páginas', paginas, '· longas', longas)
if falta := sorted(k for k, v in lang.items() if 'A_DEFINIR' in v): print('FALTA DEFINIR antes de publicar:', *falta)
