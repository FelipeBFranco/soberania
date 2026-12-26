# Capital

Cidade medieval murada de 160×160, montada por script. O centro é a praça, onde o jogador nasce.

## Arquivos
- `gerar_capital.py JAR_DO_MINECOLONIES capital.schem`: monta a cidade. Mesmo jar, mesmo arquivo, byte a byte.
- `conferir_capital.py capital.schem`: valida sem abrir o jogo; sai com código 1 se reprovar. Procura o registro e os mods em `../teste` (`--registro`, `--mods` e `--cliente` trocam os caminhos).
- `vistas.py capital.schem vistas`: desenha as imagens da pasta `vistas/`.
- `comum.py`: leitura e escrita de NBT, giro de blocos, luz e caminhada.

Python 3 puro (testado no 3.12).

## Medidas
- Sponge v2, DataVersion 3955, 160 × 42 × 160 (x, y, z). Norte é z = 0.
- **Chão: y = 6 dentro do schem; os pés do jogador ficam em y = 7.** Há 6 camadas de fundação abaixo do chão (y 0 a 5).
- Centro da praça: coluna (80, 80).

Starter Structure (lido no código do mod, sem teste no jogo com esta cidade):

| Opção | Valor |
|---|---|
| `generatedStructureXOffset` / `ZOffset` | -80 / -80 |
| `generatedStructureYOffset` | -7 (deixa o chão da cidade no nível do terreno; com 0 ela fica 7 blocos acima) |
| `spawnXCoordOffset` / `ZCoordOffset` | 80 / 80 |
| `spawnYCoordOffset` | 7 |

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

## Decisões
- **MineColonies e Structurize:** nenhum bloco deles fica na cidade. Cabanas viraram bancadas e estantes; os portões viraram vão aberto com grade em cima.
- **Domum Ornamentum:** as madeiras de enxaimel foram mantidas com a textura (`textureData`), porque não há equivalente vanilla. Telhados, escadas, lajes, portas e painéis viraram vanilla, para não passar de ~3000 block entities.
- **Blocos valiosos** (ouro, ferro, diamante etc.) viraram blocos sem valor, e lava virou luz.
- **Luz:** postes, lanternas e tochas; nos cantos que ainda ficavam escuros há `minecraft:light`, invisível.

## Limitações
- Nada foi aberto no jogo. Aparência, luz e caminhos foram calculados pelos scripts; as imagens usam a cor média de cada bloco, sem o modelo exato.
- Enquanto o mod não tiver o bloco `soberania:marcador`, o Starter Structure põe ar no lugar dele, sem avisar.
- São 2936 block entities pela contagem do conferidor, perto do teto de 3000. Baús, camas e estandartes entram na conta por nome do bloco.
- `fitStructureToTerrain` mede o terreno na coluna do nascimento e na do canto da cidade. Pelo código, em terreno inclinado a altura final pode errar pela diferença entre as duas.
- Os prédios são poucos modelos repetidos com madeiras diferentes. A muralha, a praça e as barracas são desenho próprio.
- Os baús vêm vazios.

## Créditos
Prédios derivados dos blueprints do [MineColonies](https://github.com/ldtteam/minecolonies) (versão 1.1.1448), licença **GPL-3**, estilos **Medieval Oak, Medieval Spruce, Medieval Dark Oak e Medieval Birch**, de autoria de Carlansor. O estilo Fortress não foi usado. Os blocos foram trocados, girados e recortados; `capital.schem` é obra derivada e segue a GPL-3.
