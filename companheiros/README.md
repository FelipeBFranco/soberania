# Soberania Companheiros

Mod próprio do modpack *Soberania: Ferro e Mana* (NeoForge 21.1.264, Minecraft 1.21.1, Java 21, GeckoLib 4.9.3).
Código sob GPL-3.0-only. Seis bichos são adaptados do Cobblemon, sob CC BY-NC 3.0 (uso não comercial); o lobo, o altar, a brasa, a espada e o escudo são nossos.
Autores, licenças e mudanças em [CREDITOS.md](CREDITOS.md). Os sons são os do próprio Minecraft.

## Os bichos
| id | Nome | Papel | Come |
|---|---|---|---|
| `lycanroc` | Lycanroc na forma do dia, lobo de juba branca | montaria que salta mais; ergue pedras do chão | carne e osso |
| `arcanine` | Arcanine, mastim laranja de pelo farto | montaria mais resistente; sopra fogo em cone | carne e osso |
| `ninetales` | Ninetales, raposa dourada de nove caudas | montaria mais rápida; nove chamas azuis | carne e osso |
| `espeon` | Espeon, gata lilás com uma gema na testa | companhia; raio psíquico que ignora armadura | peixe |
| `umbreon` | Umbreon, raposa preta de anéis que brilham | companhia; luar que fere em volta e cura o dono | carne e osso |
| `litten` | Litten, gatinha preta e vermelha | companhia; cospe brasa | peixe |
| `okami` | Okami, lobo branco com um disco de fogo nas costas | guardião; vem do chefe do templo | carne e osso, só para curar |

Os nomes vistos no jogo são os originais, iguais em todas as línguas: ficam em `NAMES`, no `arte/gerar.py`, que grava os arquivos de idioma.

## Como funciona
- **Domar, curar, criar**: a comida doma por sorte, cura e gera filhote. O Okami é a exceção: ver o templo, abaixo. Clique do dono senta e levanta. Corante pinta a coleira.
- **Montarias**: levam sela. Selada, o clique monta e agachar com clique senta; tesoura tira a sela.
- **Domado é forte** (`Species.Might`, com vida, mordida e golpe de cada um na config, em `domados`): ao ser domado, ou ao carregar de um mundo antigo,
  recebe os atributos novos, com a mesma fração de vida que tinha. Solto, tem pouca vida e só foge.
- **Luta** (`Companion`): vai atrás de quem fere o dono, de quem o dono fere, de quem o fere e de quem mira o dono a até 12 blocos. Sentado, não luta.
  Montado, não larga o rumo do dono, mas morde quem está ao alcance e solta o golpe próprio. Desiste a 32 blocos do dono.
- **Golpe próprio** (`Strike`): um por bicho, com recarga, tipo de dano (`damage_type/companheiro_*`) e pose. Pega só o alvo e quem é inimigo em volta.
- **Quem ele nunca ataca** (`Allies`): aldeões, colonos e o povo da capital (etiqueta `poupados`), o dono, o time do FTB Teams e aliados, o grupo da
  guilda, e tudo o que é deles: bichos, súditos e invocações do Tensura, sombras do Domador. Os jogadores que o dono não pode ferir também.
  Golpe perdido do lado do dono não o fere; para ferir de propósito, o dono bate agachado.
- **Desmaio**: sem vida, cai por 2 minutos e se levanta com 40% dela. Ninguém o ataca caído. Só o vazio, um comando ou o dono agachado o matam.
- **Cura**: 2% da vida por segundo depois de 10 s sem luta; comida cura pelo menos 15%.
- **Cresce** com o Tensura: matar dá EP a ele, como a qualquer criatura do pack, e cada vez que o EP dobra ele ganha 10% de vida, mordida e golpe, até o dobro.
  Matar um deles não dá EP (`tensura:ep_drop_excluded`), para ninguém os criar para isso.
- **Guardião**: tudo o que está acima, e o disco solta espadas e abre um escudo no golpe contra o dono, com recarga. As espadas e o escudo são
  entidades, por isso todos em volta veem.
- **Encontros** (`wild/Meetings.java`, `[encontros]` na config): é daqui que vem quase todo achado. O jogo só cria animais quando a terra nasce, ou com
  menos de dez deles por jogador em volta, o que num pack com dezenas de animais não acontece. Então cada jogador tem um relógio que só anda enquanto ele
  explora a superfície do mundo comum; entre 15 e 30 minutos depois (o primeiro de todos, em 5: `primeiro`), o primeiro bioma de algum deles traz um,
  34 a 62 blocos adiante. Ele chama, um aviso em cima da barra de itens diz de que lado está, e vem até perto do jogador (`vem_ate_voce`): sem isso, três
  em cada quatro passavam atrás das árvores sem ninguém ver. Vale em terra já explorada. Não vem outro se há um solto a 112 blocos; quem anda junto divide o encontro.
- **Nascimento com o terreno**: biomas em `tags/worldgen/biome/nasce`, peso 2 em `neoforge/biome_modifier`, raridade na config. Os animais do pack somam
  perto de 110 de peso por bioma: montarias (N = 8) dão um grupo a cada ~4.000 chunks do bioma, pequenos (N = 4) um a cada ~2.000. É só um extra.
  O Okami não nasce solto.
- **Comando** (nível 2): `/companheiros ver <bichos>`, `/companheiros ataque <guardião> [alvo]`, `/companheiros escudo <guardião> [protegido]`,
  `golpe <bicho> <alvo>`, `atacaria <bicho> <alvo>`, `desmaiar <bicho>`, `encontro <jogador> [agora]`, `moradas`.
- **NBT** para testes: `Owner`, `Sitting`, `Age` (do jogo), `Selado`, `CorDaColeira`, `Forte`, `Desmaio`, `RecargaDoGolpe`, `RecargaDasEspadas`, `RecargaDoEscudo`.

## O templo do Okami
O altar (`altar_do_sol`) manda em tudo: cria o Okami que dorme ao lado dele, acorda-o ao toque, guarda quem venceu e quando pode lutar de novo.
O chefe (`okami_chefe`) não é gravado no mundo; se sumir, o altar faz outro. A estrutura do templo só precisa pôr o altar no centro de uma arena
redonda e plana, com o chão na altura da base do altar. O raio vem da config (24) ou da etiqueta `Raio` do altar.

- **Estados do altar** (`estado`): `dormindo`, `em_luta`, `vencido`. Sem ninguém vivo na arena por 5 segundos, ele volta a dormir com a vida cheia.
- **Fases**, a cada quarto da vida: 1 mordida, investida e varrida do disco; 2 mais chuva de espadas e onda no chão, que vêm juntas; 3 mais as
  investidas em sequência e o escudo que explode se não for quebrado; 4 o disco vira sol e queima a arena toda, menos os círculos azuis, que a cada
  sol voltam antes, menores e andando. A cada fase os avisos e as pausas encurtam e os golpes se emendam mais. Entre uma e outra ele ruge, e nada o fere.
- **Fim**: depois de 10 minutos a arena esquenta e tira vida de todos, cada vez mais, e ele quase não descansa.
- **Entre os golpes** ele ronda a uns 8 blocos do alvo, salta para trás se alguém chega perto e afasta quem entraria no corpo dele. O escudo e o
  sol começam ao lado do altar: se está longe, ele salta para lá antes.
- **Luz**: pintura própria (`okami_chefe.png`), em que as marcas e o aro do disco brilham, e uma luz fraca no pelo (`AuraLayer`).
- **Avisos**: laranja no chão é onde vai doer, azul é onde não dói. A onda se pula.
- **Vida**: 3300, mais 90% por jogador a mais (acima de 1024 é o AttributeFix, do pack, que permite). Um golpe tira no máximo 24. Cada jogador, com tudo
  que é dele (flecha, bicho, servo do Tensura, sombra do Domador), tira no máximo 12 por segundo, e guarda até 3 segundos disso enquanto não alcança.
  Vale também para mods que mexem direto na vida. A única cura é a do escudo que ninguém quebrou.
- **Dano**: cada golpe é um tipo próprio (`damage_type/`), com uma parte comum, que a armadura baixa, e uma parte da vida máxima do alvo, que armadura,
  encantamento e efeito não baixam (`SunHit`). O que habilidade ou barreira tira antes da armadura vale para as duas. Com Tensura, a resistência a ataque
  físico não o anula; a nulificação anula só mordida, investida e varrida. Escudo na mão corta o dano comum e metade da outra parte, menos no sol
  e no calor. Um golpe só tira no máximo 60% da vida, e a armadura gasta só pela parte comum.
- **Sem atalho**: só fere quem está na arena, e bicho só com o dono nela. Durante a luta nada se põe nem se quebra na arena (`ArenaEvents`). Preso, ele
  salta para o altar. As espadas vão atrás de quem fica no ar. Efeitos, congelamento, empurrão e mudança de atributo de outros mods não pegam.
- **Dificuldade**: tudo em `okami`, na config; `okami.dificuldade` (1.0) multiplica vida e dano e encurta pausas e avisos, nunca abaixo de 0,6 s.
- **Quem lutou**: quem acertou, foi acertado, tem o bicho ou servo que acertou, ou ficou 30 segundos na arena.
- **Vitória**: ele se rende e se deita. Cada um que lutou ganha o avanço `soberania_companheiros:vencer_okami` e uma Brasa do Sol, que só serve a ele,
  e a oferece ao Okami: aceita sempre, um Okami para cada um. Ele não procria, e o chefe não solta item nenhum além da brasa. Quem perdeu a brasa toca o altar e recebe outra. Está tudo em `temple/SunPact.java`.
- **Experiência**: para cada um que lutou, 24.000 pontos na primeira vitória e 1.000 nas outras, o dobro do dragão do End. Sai aos poucos, em
  orbes nossas que só voam para o dono (`SunOrb`): as do jogo vão para quem estiver perto, e outros mods as juntam e puxam. O altar guarda
  o que falta entregar; quem estava fora do servidor recebe tudo ao voltar à arena.
- **Comandos**: `/companheiros chefe <invocar|fase n|vida n|golpe nome|tempo segundos|vencer|descansar|estado>`, no altar mais perto, até 64 blocos.
- `fight/` tem as contas e a escolha dos golpes sem o jogo; `sh gradlew regras` as confere, estima a duração da luta, e todo `build` também.

## Arte
`arte/cobblemon` guarda os originais, `arte/adaptados.py` os transforma nos seis bichos e `arte/okami.py` descreve o lobo, a espada e o escudo.
`arte/chefe.py` tem as poses e os golpes do chefe, `arte/altar.py` o altar, a brasa e as marcas no chão.
`python3.12 -I arte/gerar.py` grava os recursos e mostra escala, passo e assento para o `Species.java`.
`python3.12 -I arte/desenhar.py <pasta> [bichos]` desenha tudo sem o jogo (precisa do numpy).

## Compilar
Usa os jars de `../bridge/libs` (ver `bridge/README.md`). `sh gradlew build`; o jar sai em `build/libs`.
