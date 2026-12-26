"""Gera o Livro da Soberania (Modonomicon): dados em soberania-data e textos em soberania-pt-br. Uso: python tools/gerar_livro.py
Edite os textos AQUI, nunca nos JSON. Página de texto cabe ~300 letras com título; com imagem, ~110."""
import json, os, shutil
R = os.path.dirname(os.path.abspath(__file__)) + '/../config/openloader/packs/'
D = R + 'soberania-data/data/soberania/modonomicon/books/livro/'; L = R + 'soberania-pt-br/assets/soberania/lang/'
T = lambda titulo, texto: {'type': 'text', 'title': titulo, 'text': texto}
def F(img, texto='', titulo=''): return {'type': 'image', 'images': [f'soberania:textures/gui/livro/gravura_{i}.png' for i in img.split()], 'border': False, 'title': titulo, 'text': texto}
def I(item, titulo, texto): return {'type': 'spotlight', 'item': {'item': item}, 'title': titulo, 'text': texto}
def C(receita, texto='', segunda=None): return {'type': 'crafting_recipe', 'recipe_id_1': receita, 'text': texto, **({'recipe_id_2': segunda} if segunda else {})}
def E(ent, nome, texto, escala=.8): return {'type': 'entity', 'entity_id': ent, 'name': nome, 'text': texto, 'scale': escala}
def ir(texto, destino): return f'[{texto}](entry://soberania:livro/{destino})'
N = '\\\n\\\n'  # parágrafo
# capítulo: (id, nome, ícone, [ (id, nome, descrição, ícone, x, y, forma, pais, páginas) ])   forma: 0 quadrado, 1 estrela, 2 redondo; ouro = principal
LIVRO = [
 ('comeco', 'Comece aqui', 'soberania:livro_da_soberania', 'comeco', [
  ('bem_vindo', 'Bem-vindo', 'O que é este mundo', 'soberania:livro_da_soberania', 0, 0, (1, 1), [], [
    F('emblema', 'Um modpack brasileiro sobre reencarnar fraco e terminar com uma coroa.'),
    T('Soberania', 'Você morreu e acordou aqui, num mundo em que até a pedra tem magia.' + N + 'A ideia é uma só: **ficar forte, juntar súditos e erguer um reino** com máquinas e magia trabalhando juntas.' + N + 'Não existe ordem obrigatória. Este livro só mostra os caminhos.'),
    T('Os quatro pilares', '**Reino:** uma colônia viva, com gente que mora e trabalha.' + N + '**Ferro:** máquinas, energia e automação.' + N + '**Mana:** feitiços, rituais e os seus poderes.' + N + '**Mundo:** masmorras, chefes e outras dimensões.'),
    T('Está perdido?', 'Leia ' + ir('A sua primeira hora', 'comeco/primeira_hora') + '.' + N + 'Não gostou da raça ou das habilidades? Veja ' + ir('Nascer de novo', 'comeco/renascer') + '.' + N + 'Sem ideia do que fazer? Abra ' + ir('Cardápio de ideias', 'coroa/ideias') + '.' + N + 'Aperte **L** para o livro de missões: ele dá recompensas.')]),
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
    T('Você', '**K** painel: raça, EP, habilidades\\\n**Z X C** habilidades 1, 2 e 3\\\n**Alt** troca o modo da habilidade\\\n**V** esquiva\\\n**R** habilidade da raça\\\n**N** nomear uma criatura\\\n**L** livro de missões'),
    T('O resto', '**B** mochila\\\n**M** mapa; **J** marca o lugar\\\n**P** aproxima a visão\\\n**Crase** segure para minerar o veio\\\n**G** lança magia; **H** escolhe\\\n**O** livro de feitiços do Ars\\\n\\\nCom o mouse sobre um item: **R** mostra a receita, **U** mostra os usos.')]),
  ('tomo', 'O Tomo dos Guias', 'O outro livro da sua mochila', 'akashictome:tome', 2, 2, (0, 1), ['bem_vindo'], [
    I('akashictome:tome', 'Tomo dos Guias', 'Os **manuais dos mods**, num livro só. Clique com o botão direito e escolha.' + N + 'Para voltar ao Tomo, bata no ar com o livro na mão.'),
    T('Não leia tudo', 'São mais de quarenta manuais. Ninguém precisa ler todos.' + N + 'Abra o de um mod **quando for mexer nele**. Este livro aqui, o da Soberania, é o que mostra o caminho.' + N + 'Perdeu o Tomo? Um livro e uma estante fazem outro.')]),
 ]),
 ('reino', 'Reino', 'minecolonies:blockhuttownhall', 'reino', [
  ('colonia', 'Fundar a colônia', 'Do acampamento à vila', 'minecolonies:blockhuttownhall', 0, 0, (1, 1), [], [
    F('reino', 'Tudo isto foi erguido por cidadãos. Você só aponta onde.'),
    T('Como fundar', '**1.** Faça um Acampamento de Suprimentos e coloque num terreno plano de 16 por 17.' + N + '**2.** No baú dele está a **Prefeitura**. Coloque-a onde o reino vai nascer.' + N + '**3.** Faça a **Cabana do Construtor**. É ele quem ergue todo o resto.'),
    T('Gente dá trabalho', 'Cidadãos comem, dormem e pedem ferramentas. A **Prancheta** mostra o que cada um precisa.' + N + 'Boa ordem: Construtor, Taverna, Lenhador, Fazendeiro, casas, Torre de Guarda.' + N + 'Com dez cidadãos a vila chama atenção, e os invasores vêm.')]),
  ('nomear', 'Dar um nome', 'O primeiro súdito', 'minecraft:name_tag', 2, -1, (0, 0), ['colonia'], [
    E('tensura:goblin', 'Goblin', 'Olhe para a criatura e aperte **N**.'),
    T('Um presente caro', 'Dar nome a um monstro entrega a ele parte da sua magia. Ele fica mais forte, pode evoluir e passa a ser **seu**.' + N + 'Custa quase toda a sua magia, e você fica fraco por um tempo. Faça num lugar seguro.')]),
  ('vassalos', 'Vassalos', 'Seu monstro vira cidadão', 'soberania:selo_de_vassalagem', 4, 0, (1, 1), ['nomear'], [
    F('vassalos', 'Só existe aqui: o monstro que você nomeou vira morador da sua colônia.'),
    T('O juramento', '**1.** Tenha uma colônia com Taverna.' + N + '**2.** Leve o monstro nomeado para dentro dela.' + N + '**3.** Use o Selo nele. Ele jura lealdade e aparece na Taverna.' + N + '**4.** Contrate. Ele trabalha como qualquer cidadão, **com a cara que tinha**.'),
    C('soberania:ponte/selo_de_vassalagem', 'Uma receita faz dois Selos.')]),
  ('oficios', 'Artesãos do reino', 'O que só a colônia faz barato', 'soberania:peca_de_mestre', 2, 1, (0, 0), ['colonia'], [
    I('soberania:peca_de_mestre', 'Peça de Mestre', 'O **Ferreiro** faz com ferro e liga de andesito, depois da pesquisa na Universidade. Abre a Mão de Latão, o Infusor Metalúrgico e mais.'),
    I('soberania:sigilo_arcano', 'Sigilo Arcano', 'O **Feiticeiro** no nível 2 faz com papel, lápis-lazúli e Gema de Fonte. Abre o Livro de Mago, a Forja de Pergaminhos e mais.'),
    T('Encomende', 'Use a **Caixa postal** da colônia para pedir.' + N + 'Quanto maior o nível da cabana, mais peças por encomenda.' + N + 'Sem colônia também dá, à mão, mas pede o cristal de um monstro com 3.000 EP ou mais.'),
    I('mekanism:steel_casing', 'O Mecânico', 'No nível 2, a **Cabana do Mecânico** monta o miolo das máquinas do Mekanism, do Ender IO e do Industrial Foregoing.' + N + 'Saem **dois** pelo preço de um. Se vai montar fábrica, contrate um.')]),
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
    T('Maestria', 'Toda habilidade tem uma barra. Quanto mais usa, mais enche, e cheia ela melhora.' + N + 'Coloque as preferidas em **Z**, **X** e **C** pelo painel **K**.' + N + 'Quem tem o **Grande Sábio** ganha uma conselheira com voz própria: aperte **Y**.')]),
  ('feiticos', 'Feitiços', 'Três jeitos de fazer magia', 'ars_nouveau:novice_spell_book', 2, 1, (0, 0), ['ep'], [
    T('Escolha o seu', '**Ars Nouveau:** você monta o feitiço com peças, como uma frase. *Projétil + Dano* já mata zumbi.' + N + '**Iron\'s Spells:** feitiços prontos em pergaminhos e grimórios. Ache em masmorras e lance com **G**.' + N + '**Occultism:** desenhe um círculo com giz e chame espíritos para trabalhar.'),
    I('ars_nouveau:novice_spell_book', 'Livro de Novato', 'O começo do Ars. As peças novas se aprendem na Mesa do Escriba. Abra o livro com **O**.')]),
  ('antigas', 'Artes antigas', 'Rituais, bruxaria e estrelas', 'hexerei:mixing_cauldron', 4, 0, (0, 1), ['feiticos'], [
    T('Para quem quer mais', '**Hexerei:** caldeirão, ervas e uma vassoura que voa.' + N + '**Nature\'s Aura:** a força do próprio terreno. Gaste demais e a terra sente.' + N + '**Astral Sorcery:** magia feita de noite, com a luz das constelações.'),
    T('As mais escuras', '**EvilCraft:** poder tirado de sangue.' + N + '**Forbidden Arcanus:** a forja de Hefesto e as almas.' + N + '**Mahou Tsukai:** círculos, espadas projetadas e olhos místicos.' + N + 'O manual de cada uma está no **Tomo dos Guias**.')]),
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
  ('chefes', 'Chefes', 'Quando se achar forte', 'minecraft:wither_skeleton_skull', 2, 1, (0, 0), ['explorar'], [
    T('Meça antes', 'Aqui os chefes dos outros mods também têm **EP** e rendem poder de verdade ao cair.' + N + 'O **Cataclysm** traz os maiores. Procure as estruturas deles com a Bússola do Explorador.' + N + 'Viu terra queimada ou congelada? É ninho de **dragão**.' + N + 'Leve súditos fortes: eles lutam ao seu lado.')]),
 ]),
 ('coroa', 'A Coroa', 'soberania:coracao_do_reino', 'coroa', [
  ('diferente', 'O que só tem aqui', 'Por que não é só mais um pack', 'minecraft:nether_star', 0, 0, (1, 1), [], [
    T('Tudo se encaixa', '**Você nasce monstro**, ou humano, elfo, slime, e evolui.' + N + '**Seu monstro vira cidadão**, com nome, rosto e emprego.' + N + '**A colônia abastece as máquinas e a magia**, e elas devolvem o favor.' + N + '**Todo inimigo tem EP**, de um coelho a um chefe.'),
    T('Receitas trocadas', 'Algumas receitas pedem peças de outro pilar. Quem só faz máquina uma hora precisa de um mago, e o contrário também.' + N + 'O item avisa: *Soberania: receita alterada*. Na dúvida, passe o mouse e aperte **R**.')]),
  ('coracao', 'Coração do Reino', 'O encontro dos quatro pilares', 'soberania:coracao_do_reino', 2, -1, (1, 0), ['diferente'], [
    I('soberania:coracao_do_reino', 'Coração do Reino', 'Junta o Ferreiro, o Feiticeiro e o cristal de um monstro com **9.000 EP** ou mais.'),
    T('O que ele abre', 'É a melhor meta de longo prazo: pede colônia, máquina, magia e força. Com ele você faz:\n\n- Controlador ME\n- Mineradora Digital\n- Reator de Fusão\n- Livro de Arquimago\n- tudo que está em [Recurso sem fim](entry://soberania:livro/ferro/sem_fim)')]),
  ('ideias', 'Cardápio de ideias', 'Para quando bater o tédio', 'minecraft:cake', 2, 1, (0, 0), ['diferente'], [
    T('Uma noite', '- achar um Obelisco novo\n- montar um feitiço e testar num zumbi\n- domar a Roda d\'Água\n- nomear um lobo e levar para caçar\n- limpar uma masmorra\n- ler o painel **K** inteiro'),
    T('Um fim de semana', '- colônia com dez cidadãos\n- três vassalos de raças diferentes\n- minério dobrando sozinho\n- primeiro chefe da Floresta do Crepúsculo\n- evoluir de raça\n- uma rede de Obeliscos\n- voar de vassoura'),
    T('Uma vida inteira', '- Prefeitura no nível 5\n- Coração do Reino\n- virar Herói ou Lorde Demônio\n- reator de fusão ligado\n- grimório de Arquimago\n- pisar em Marte\n- criar um dragão\n- um castelo que assuste quem chega\n- e, claro, a coroa')]),
 ]),
]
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
