# Soberania Companheiros

Mod próprio do modpack *Soberania: Ferro e Mana* (NeoForge 21.1.264, Minecraft 1.21.1, Java 21, GeckoLib 4.9.3).
Código sob GPL-3.0-only. Seis bichos são adaptados do Cobblemon, sob CC BY-NC 3.0 (uso não comercial); o lobo, o altar, a brasa, a espada e o escudo são nossos.
Autores, licenças e mudanças em [CREDITOS.md](CREDITOS.md). Os sons são os do próprio Minecraft.

## Os bichos
| id | Nome | Papel | Come |
|---|---|---|---|
| `lycanroc` | Lycanroc na forma do dia, lobo de juba branca | montaria que salta mais | carne e osso |
| `arcanine` | Arcanine, mastim laranja de pelo farto | montaria mais resistente | carne e osso |
| `ninetales` | Ninetales, raposa dourada de nove caudas | montaria mais rápida | carne e osso |
| `espeon` | Espeon, gata lilás com uma gema na testa | companhia | peixe |
| `umbreon` | Umbreon, raposa preta de anéis que brilham | companhia | carne e osso |
| `litten` | Litten, gatinha preta e vermelha | companhia | peixe |
| `okami` | Okami, lobo branco com um disco de fogo nas costas | guardião; vem do chefe do templo | carne e osso, só para curar |

Os nomes vistos no jogo são os originais, iguais em todas as línguas: ficam em `NAMES`, no `arte/gerar.py`, que grava os arquivos de idioma.

## Como funciona
- **Domar, curar, criar**: a comida doma por sorte, cura e gera filhote. O Okami é a exceção: ver o templo, abaixo. Clique do dono senta e levanta. Corante pinta a coleira.
- **Montarias**: levam sela. Selada, o clique monta e agachar com clique senta; tesoura tira a sela.
- **Guardião**: o disco solta espadas em quem ataca o dono e abre um escudo no golpe, com recarga. Poupa o dono, os bichos dele e
  o time do FTB Teams, que é opcional. As espadas e o escudo são entidades, por isso todos em volta veem.
- **Nascimento**: biomas em `tags/worldgen/biome/nasce`, peso em `neoforge/biome_modifier`, raridade em `config/soberania_companheiros-common.toml`.
  Em cada chunk novo o jogo tenta em média 1 grupo de animais a cada 9 chunks e sorteia a espécie pelo peso: os nossos têm 2 num total perto de 50.
  Disso, só um em N chunks aceita o bicho. Montarias, N = 8: um grupo a cada ~1.800 chunks do bioma. Pequenos, N = 4: um a cada ~900.
  Os outros mods que põem animais no bioma deixam os nossos ainda mais raros. O Okami não nasce solto.
- **Comando** (nível 2): `/companheiros ver <bichos>`, `/companheiros ataque <guardião> [alvo]`, `/companheiros escudo <guardião> [protegido]`.
- **NBT** para testes: `Owner`, `Sitting`, `Age` (do jogo), `Selado`, `CorDaColeira`, `RecargaDasEspadas`, `RecargaDoEscudo`.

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
