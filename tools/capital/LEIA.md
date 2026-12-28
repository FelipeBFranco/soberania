# Capital

A sede da Tecnocracia Stifler: cidade murada de 257×337, montada só por este código, sem planta de terceiros. Ferro (latão, cobre, aço, engrenagens, trem suspenso) e mana (cristal, runas, torres, pontes de luz). A praça, onde o jogador nasce, olha de frente para a cidadela do imperador.

## Arquivos
- `gerar_capital.py capital.schem`: monta a cidade. Mesmo código, mesmo arquivo, byte a byte. `--rascunho` pula a luz invisível. Escreve também `flutuantes.txt`, a lista dos cristais que flutuam de propósito.
- `pecas.py`: paleta e peças (paredes, telhados, engrenagens, relógio, cristais, móveis). `castelo.py`: cidadela, esplanada e monumentos da praça. `monumento.py`: a Engrenagem das Duas Metades, no sul da praça. `edificios.py`: os outros prédios.
- `conferir_capital.py capital.schem --registro … --mods … [--cliente …]`: valida sem abrir o jogo; sai com código 1 se reprovar.
- `letreiros.py`: lugar, tipo e cor dos letreiros flutuantes. Rode depois de mudar: ele grava o `letreiros.json` do bridge.
- `gerar_conserto.py antiga.schem nova.schem n`: a lista de blocos que uma capital já erguida precisa trocar (veja Conserto).
- `Vistas.java`: desenha a cidade com os modelos e texturas dos jars, de dia e de noite. `java -Xmx6g Vistas.java capital.schem pasta cenas.txt --mods pasta_dos_mods [--so nome,nome] [--skins pasta] [--rei skin.png]`. Com `--skins` os moradores aparecem nos postos, parados, com as mesmas contas de pose do jogo; `--rei` é a skin de quem faz o imperador, que no jogo vem da conta escrita no `rei.json`. `fuzil` no lugar do schem desenha só o Fuzil Arcano, e `arma`, só a arma do imperador, de perfil; `--tique n` escolhe o momento da animação dela. Precisa do Java 21.
- `cenas.txt`: as cenas. `nome iso giro px [x0 z0 x1 z1 [y1]] [noite]` (giro 0 a 3), `nome topo px`, `nome olho x y z alvoX alvoY alvoZ [abertura largura altura] [noite]`.
- `luzes.txt`: luz de cada bloco. `comum.py`: NBT, giro, caminhada, luz. `skins_da_corte.py`: skins do conselheiro, do mago e do guarda imperial. `fuzil_arcano.py`: modelo e textura do fuzil dos guardas; lê a pose dos braços no `GuardPose.java`, então rode de novo se ela mudar.
- `imperador.py`: pose, armadura, diadema, assento e arma (o Desmontador Arcano: um Atomic Disassembler forjado no reino, de modelo e pintura próprios, que flutua, só enfeite) do imperador (`imperador.json`, `imperador.png` e `imperador_brilho.png`, em `assets/soberania_bridge`). Só a armadura tem textura daqui, com manoplas e botas; corpo, rosto e cabelo são a skin da conta, com as duas camadas e braço largo ou fino.

Python 3 puro (testado no 3.12).

## Medidas
- Sponge v2, DataVersion 3955, 257 × 159 × 337 (x, y, z). Norte é z = 0. No código, z vai de -80 a 256: no schem soma-se 80.
- **Chão: y = 6 dentro do schem; os pés do jogador ficam em y = 7.** Há 6 camadas de fundação abaixo do chão (y 0 a 5).
- Centro da praça: coluna (128, 208). Largura ímpar, para a simetria ser exata.
- Cidadela: 205 de frente, terraço 10 acima da rua, ponta do cristal 150 acima da rua. A rua não pode passar de y 166, senão o castelo bate no teto do mundo; o `CapitalSite` recusa terreno mais alto.
- **A coluna do centro da praça tem de ficar sem nada em cima:** o jogo põe quem renasce no bloco mais alto dela.
- Da praça ao limite norte, com os 64 blocos de proteção, dá 272: aquém dos 300 que as missões pedem de distância.

## Engrenagem das Duas Metades
No sul da praça, sobre a avenida (eixo em x 128, z 229): uma roda dentada em pé, meio enterrada, com 25 de largura, 18 acima da rua (contando os brotos de cristal) e passagem de 9 livres por dentro. Metade oeste de cobre e latão, metade leste de cristal, como as alas da cidadela. No alto, a costura acesa e a engrenagem da casa; no vão, as luzes nos raios da Roda do Dharma. Sem letras e sem figura humana. As medidas estão no começo do `monumento.py`: a roda é vazada, baixa e com um vão entre dentes no alto para deixar ver o portal, o relógio e as torres do castelo. Aumentar `EIXO` ou pôr um dente no alto tapa o relógio.

## Como ela entra no mundo
O arquivo vai para `bridge/src/main/resources/capital/capital.schem`. O `soberania_bridge` escolhe terreno plano e seco perto do ponto inicial, cola a cidade, completa a fundação, acerta os 24 blocos em volta (veja Arredores) e põe uma pessoa em cada marcador. Em servidor dedicado o terreno é gerado aos poucos, antes da colagem, para o watchdog não derrubar o servidor.

**Mundos antigos:** `capital-160x160.schem` e `capital-257x257.schem` são as cidades anteriores. O mundo guarda o tamanho da cidade que recebeu, e o mod usa a planta de mesma largura e comprimento; sem isso, `recolar` poria a cidade nova sobre os vizinhos. Não apague esses arquivos. Ao publicar outra planta, guarde a atual como `capital-257x337.schem` e mude o tamanho da nova: posto de guarda que muda de lugar conta como pessoa nova.

## Conserto da cidade já erguida
Mudou a planta sem mudar o tamanho? O mundo que já tem capital não é recolado: recebe só a diferença.
1. Tire a planta publicada do git: `git show <versão>:bridge/src/main/resources/capital/capital.schem > antiga.schem`.
2. `gerar_conserto.py antiga.schem capital.schem <n>`, com `n` um acima do último, e suba `CapitalSwaps.LATEST` no bridge.

Cada mundo guarda o número do último conserto e faz os que faltam uma vez só, na subida do servidor. O chão é carregado em segundo plano e as trocas saem aos poucos, por tique. Só é trocado o bloco que continua como a cidade foi entregue: o que alguém pôs, tirou ou mudou fica. Porta é tudo ou nada: se uma das folhas foi mexida, o par inteiro fica como está. O registro diz quantos blocos foram trocados, quantos já estavam certos e quais ficaram. `/soberania capital consertar` (permissão 3) repassa todos. Conserto publicado não se edita: faça outro.

## Arredores
O `CapitalBelt` mede o chão de verdade logo fora do cinturão de 24 blocos (ignora copa de árvore, tronco e ilha flutuante) e faz uma rampa regular da rua até ele. Cidade nova já nasce assim. Até a 0.24.0-beta.1 o cinturão tomava copas e ilhas por chão e erguia barrancos em volta da cidade, um deles na frente do portão norte e outro na do oeste.

Na cidade já erguida nada muda sozinho: `/soberania capital arredores ver` (permissão 3) só conta o que mudaria e `/soberania capital arredores` faz, aos poucos, por tique. Coluna com bloco que não é natural, e as vizinhas a até 2 blocos, ficam como estão. Natural é o que está na etiqueta `soberania_bridge:terreno`: bloco de terreno de mod que faltar nela só deixa a coluna sem acerto. Repetir não muda mais nada. Faça cópia do mundo antes: não há como desfazer.

## Ar da cidade
No mundo do servidor a cidade nasceu sobre um pedaço de Floresta Ancestral do Tensura, com 6.667 magículas por chunk em vez de 500, e isso envenena quem ainda tem pouca energia. `CapitalEvents.onBadAir` barra só o veneno que vem do bioma, só para jogador e só na cidade e no cinturão. Veneno de comida, de magia e de quem passou do próprio limite de magícula segue igual, e fora do cinturão a floresta continua perigosa.

## Portas
- `porta()` do `pecas.py` põe as dobradiças nas pontas, para as folhas se abrirem do meio para fora. Use só porta que abre com a mão: ferro e `forbidden_arcanus:deorum_door` pedem redstone.
- Portas em par abrem juntas com um clique, no mundo inteiro, pelo `DoorPairs` do bridge (`portas.abrem_em_par`).
- O conferidor reprova folha que não abre com a mão, dobradiça trocada, metade sem par e passagem tapada de qualquer um dos lados.

## Letreiros
São desenhados na tela de cada jogador, sem bloco nem entidade: não há o que quebrar, empurrar, limpar ou duplicar. O servidor só avisa onde a cidade está.
- Tipos: `marco` (de muito longe), `predio`, `ala` (compra e venda), `banca` e `dentro`. Tamanho e alcance de cada um: `Kind`, em `client/SignScenes.java`. Cores: `ouro` (reino e ferro) e `mana` (magia).
- Texto: `soberania_bridge.letreiro.<id>` e `.linha`, nas duas línguas. A linha aparece só de perto e tem de dizer a verdade.
- O jogador liga, desliga, aproxima e aumenta em `letreiros.*`, no `soberania_bridge-common.toml` dele.
- O conferidor reprova letreiro sem texto, dentro de bloco ou tapado para quem chega.

## Planta
- Norte: cidadela. Escadaria de 49 de largura entre dois autômatos, pátio de honra, portal com o relógio, sala do trono, nave da engenharia e da magia, ala das máquinas (oeste) e ala do cristal (leste). Entre ela e a praça, a esplanada. Noroeste: academia (santuário, biblioteca, observatório, torres). Nordeste: indústria (casa de força, fábrica, gasômetros, cais).
- Oeste: casa da guilda, casas de mago, quartel, taverna. Leste: forja, estação, alquimista, dirigível.
- Sul: mercado coberto e padaria. Sudoeste: 16 casas. Sudeste: 8 casas e os jardins mecânicos.
- Muralha com 4 torres de canto, 10 torres de bobina e 4 portões de 7 blocos (x de 125 a 131, z de 205 a 211). Trem suspenso por dentro dela.

## NPCs
Bloco `soberania:marcador`, block entity `{Id:"soberania:marcador", npc:"<id>"[, yaw:<graus>]}`. Um id pode se repetir: o primeiro é guardado no mundo como `id`, os outros como `id@x,y,z`, e ninguém vem duas vezes. Com `yaw` (0 sul, 90 oeste, 180 norte, 270 leste) a pessoa monta guarda naquela direção; sem ele, olha para a praça.

| npc | x, y, z | onde |
|---|---|---|
| capital | 128, 7, 208 | centro da praça |
| rei | 128, 22, 49 | sentado no trono |
| engenheiro | 108, 17, 70 | nave oeste da sala do trono |
| mago_da_corte | 148, 17, 70 | nave leste da sala do trono |
| capitao | 135, 17, 112 | pátio de honra |
| guilda | 64, 7, 180 | balcão da guilda |
| cambista | 100, 7, 221 | barraca amarela |
| mercador_de_mapas | 155, 7, 195 | barraca roxa |
| ferreiro | 191, 7, 190 | forja |
| alquimista | 190, 7, 229 | laboratório |
| taverneiro | 79, 7, 231 | taverna |
| padeiro | 105, 7, 298 | padaria |
| sacerdote | 51, 8, 129 | santuário |
| feira_construcao, feira_sementes, feira_pecas, feira_mana, feira_mantimentos | galeria da feira, de norte a sul | ala oeste, de compra |
| compra_colheitas, compra_minerios, compra_madeira_pedra, compra_espolios, compra_curiosidades | galeria da feira, de norte a sul | ala leste, de venda |
| feira_flores, feira_criacao, feira_armazem, feira_reliquias | `FEIRANTES` no `gerar_capital.py` | barracas da praça |
| guarda_imperial (24) | | 6 na escadaria, 4 diante do portal, 6 na sala do trono, 8 nos portões |

As falas do guarda são chaves `soberania_bridge.npc.guarda_imperial.*` nos arquivos de idioma do bridge: cada jogador lê na sua língua. `"sayings"` no JSON é a lista de frases dele: uma é sorteada a cada conversa, no lugar do texto de `start`, e de vez em quando um guarda solta outra sozinho (`guardas.*` no `soberania_bridge-common.toml` muda a pausa ou desliga). Os textos escritos direto no JSON do NPC continuam valendo.

`"pose": "trono"` no JSON senta a pessoa como o imperador: armadura, assento próprio por dentro do trono de pedra, o Desmontador Arcano flutuando à esquerda dele e a Roda do Dharma sobre a cabeça, girando devagar e sem som (`WheelIdle`). O lugar e o ritmo da arma ficam em `ARMA`, no `imperador.py`, e quem a move no jogo é o `Disassembler`; o `EmperorModelTest` varre a animação e confere que ela não encosta em nada. A silhueta de perfil é a do original de propósito: enriqueça sem mudar essa leitura, e sem nada solto em volta. O corpo fica preso ao lugar e a cabeça só acompanha de leve quem chega.

## Decisões
- Só blocos decorativos. Nada com tela, inventário, energia ou metal nobre. As portas do Create têm block entity, por isso as portas são de cobre do jogo.
- `honeycomb_block` faz o dourado vivo dos relógios.
- A colagem não atualiza vizinhos: ligações de vidro, cerca e escada saem prontas daqui (`conectar`).
- Onde lanterna e cristal não alcançam há `minecraft:light`, invisível.
