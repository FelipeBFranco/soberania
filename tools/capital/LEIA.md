# Capital

A sede da Tecnocracia Stifler: cidade murada de 257×257, montada só por este código, sem planta de terceiros. Ferro (latão, cobre, aço, engrenagens, trem suspenso) e mana (cristal, runas, torres, pontes de luz). O centro é a praça, onde o jogador nasce.

## Arquivos
- `gerar_capital.py capital.schem`: monta a cidade. Mesmo código, mesmo arquivo, byte a byte. `--rascunho` pula a luz invisível. Escreve também `flutuantes.txt`, a lista dos cristais que flutuam de propósito.
- `pecas.py`: paleta e peças (paredes, telhados, engrenagens, relógio, cristais, móveis). `edificios.py`: os prédios.
- `conferir_capital.py capital.schem --registro … --mods … [--cliente …]`: valida sem abrir o jogo; sai com código 1 se reprovar.
- `Vistas.java`: desenha a cidade com os modelos e texturas dos jars, de dia e de noite. `java -Xmx6g Vistas.java capital.schem pasta cenas.txt --mods pasta_dos_mods [--so nome,nome]`. Precisa do Java 21.
- `cenas.txt`: as cenas. `nome iso giro px [x0 z0 x1 z1 [y1]] [noite]` (giro 0 a 3), `nome topo px`, `nome olho x y z alvoX alvoY alvoZ [abertura largura altura] [noite]`.
- `luzes.txt`: luz de cada bloco. `comum.py`: NBT, giro, caminhada, luz. `skins_da_corte.py`: skins do conselheiro e do mago.

Python 3 puro (testado no 3.12).

## Medidas
- Sponge v2, DataVersion 3955, 257 × 120 × 257 (x, y, z). Norte é z = 0.
- **Chão: y = 6 dentro do schem; os pés do jogador ficam em y = 7.** Há 6 camadas de fundação abaixo do chão (y 0 a 5).
- Centro da praça: coluna (128, 128). Lado ímpar, para a simetria ser exata.
- O tamanho é 1,6 vez o lado da cidade antiga: o muro ainda cabe na distância de visão de quem está na praça, e a cidade mais os 64 blocos de proteção ficam aquém dos 300 que as missões pedem de distância.

## Como ela entra no mundo
O arquivo vai para `bridge/src/main/resources/capital/capital.schem`. O `soberania_bridge` escolhe terreno plano e seco perto do ponto inicial, cola a cidade, completa a fundação, suaviza 24 blocos em volta e põe uma pessoa em cada marcador. Em servidor dedicado o terreno é gerado aos poucos, antes da colagem, para o watchdog não derrubar o servidor.

**Mundos antigos:** `capital-160.schem` é a cidade anterior. O mundo guarda a largura da cidade que recebeu, e o mod usa a planta dessa largura; sem isso, `recolar` poria a cidade nova sobre os vizinhos. Não apague esse arquivo. Se a planta mudar de largura outra vez, guarde a atual como `capital-257.schem`.

## Planta
- Norte: palácio, com a sala do trono e a torre do relógio. Noroeste: academia (santuário, biblioteca, observatório, torres). Nordeste: indústria (casa de força, fábrica, gasômetros, cais).
- Oeste: casa da guilda, casas de mago, quartel, taverna. Leste: forja, estação, alquimista, dirigível.
- Sul: mercado coberto e padaria. Sudoeste: 16 casas. Sudeste: 8 casas e os jardins mecânicos.
- Muralha com 4 torres de canto, 8 torres de bobina e 4 portões de 7 blocos (x ou z de 125 a 131). Trem suspenso por dentro dela.

## NPCs
Bloco `soberania:marcador`, block entity `{Id:"soberania:marcador", npc:"<id>"}`. Posição no schem:

| npc | x, y, z | onde |
|---|---|---|
| capital | 128, 7, 128 | centro da praça |
| rei | 128, 14, 33 | estrado do trono |
| engenheiro | 122, 11, 40 | sala do trono, lado das máquinas |
| mago_da_corte | 134, 11, 40 | sala do trono, lado do círculo |
| capitao | 134, 11, 70 | pórtico do palácio |
| guilda | 64, 7, 100 | balcão da guilda |
| cambista | 100, 7, 141 | barraca amarela |
| mercador_de_mapas | 155, 7, 115 | barraca roxa |
| ferreiro | 191, 7, 110 | forja |
| alquimista | 190, 7, 149 | laboratório |
| taverneiro | 79, 7, 151 | taverna |
| padeiro | 105, 7, 218 | padaria |
| sacerdote | 51, 8, 49 | santuário |

## Decisões
- Só blocos decorativos. Nada com tela, inventário, energia ou metal nobre. As portas do Create têm block entity, por isso as portas são de cobre do jogo.
- `honeycomb_block` faz o dourado vivo dos relógios.
- A colagem não atualiza vizinhos: ligações de vidro, cerca e escada saem prontas daqui (`conectar`).
- Onde lanterna e cristal não alcançam há `minecraft:light`, invisível.
