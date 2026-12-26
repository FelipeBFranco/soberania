# Capital

Cidade medieval murada de 160×160, montada por script. O centro é a praça, onde o jogador nasce.

## Arquivos
- `gerar_capital.py JAR_DO_MINECOLONIES capital.schem`: monta a cidade. Mesmo jar, mesmo arquivo, byte a byte.
- `conferir_capital.py capital.schem`: valida sem abrir o jogo; sai com código 1 se reprovar. Precisa do despejo de registro e dos mods de uma instalação do pack: `--registro`, `--mods` e `--cliente` dizem onde estão.
- `vistas.py capital.schem vistas`: desenha as imagens da pasta `vistas/`.
- `skins_da_corte.py`: desenha as skins do conselheiro e do mago da corte.
- `comum.py`: leitura e escrita de NBT, giro de blocos, luz e caminhada.

Python 3 puro (testado no 3.12).

## Medidas
- Sponge v2, DataVersion 3955, 160 × 42 × 160 (x, y, z). Norte é z = 0.
- **Chão: y = 6 dentro do schem; os pés do jogador ficam em y = 7.** Há 6 camadas de fundação abaixo do chão (y 0 a 5).
- Centro da praça: coluna (80, 80).

## Como ela entra no mundo
O arquivo vai para `bridge/src/main/resources/capital/capital.schem`. O `soberania_bridge` escolhe terreno plano e seco perto do
ponto inicial, cola a cidade, completa a fundação, suaviza 24 blocos em volta e põe uma pessoa em cada marcador.
`/soberania capital recolar` cola de novo no mesmo lugar.

## Planta
- Muralha contínua, 4 torres de canto, torres intermediárias e 4 portões com passagem de 6 blocos (x ou z de 77 a 82). Escadas levam ao alto da muralha.
- Norte: castelo com a sala do trono. Noroeste: templo, casa da guilda, quartel. Oeste da praça: taverna. Leste: alquimista e lago. Sudeste: ferraria, tinturaria, escola, monumento. Sul: padaria e bairro de casas (22 casas ao todo na cidade).
- Praça: 6 barracas, fonte, poço, árvores. Avenidas ligam os 4 portões à praça, e a praça ao castelo.

## NPCs
Bloco `soberania:marcador`, block entity `{Id:"soberania:marcador", npc:"<id>"}`. Posição no schem e distância ao marcador da capital:

| npc | schem (x, y, z) | relativo ao centro |
|---|---|---|
| capital | 80, 7, 80 | 0, 0, 0 |
| rei | 80, 10, 30 | 0, +3, -50 |
| capitao | 76, 7, 50 | -4, 0, -30 |
| guilda | 51, 7, 66 | -29, 0, -14 |
| cambista | 64, 7, 91 | -16, 0, +11 |
| ferreiro | 110, 8, 99 | +30, +1, +19 |
| padeiro | 65, 7, 109 | -15, 0, +29 |
| alquimista | 112, 8, 66 | +32, +1, -14 |
| mercador_de_mapas | 95, 7, 68 | +15, 0, -12 |
| sacerdote | 24, 9, 48 | -56, +2, -32 |
| taverneiro | 41, 7, 94 | -39, 0, +14 |
| engenheiro | 77, 9, 32 | -3, +2, -48 |
| mago_da_corte | 83, 9, 32 | +3, +2, -48 |

## Decisões
- **MineColonies e Structurize:** nenhum bloco deles fica na cidade. Cabanas viraram bancadas e estantes; os portões viraram vão aberto com grade em cima.
- **Domum Ornamentum:** as madeiras de enxaimel foram mantidas com a textura (`textureData`), porque não há equivalente vanilla. Telhados, escadas, lajes, portas e painéis viraram vanilla, para não passar de ~3000 block entities.
- **Blocos valiosos** (ouro, ferro, diamante etc.) viraram blocos sem valor, e lava virou luz.
- **Luz:** postes, lanternas e tochas; nos cantos que ainda ficavam escuros há `minecraft:light`, invisível.

## Limitações
- São 2936 block entities pela contagem do conferidor, perto do teto de 3000. Baús, camas e estandartes entram na conta por nome do bloco.
- As imagens de `vistas.py` usam a cor média de cada bloco, sem o modelo exato.
- Os prédios são poucos modelos repetidos com madeiras diferentes. A muralha, a praça e as barracas são desenho próprio.
