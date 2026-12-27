# Soberania Companheiros

Mod próprio do modpack *Soberania: Ferro e Mana* (NeoForge 21.1.264, Minecraft 1.21.1, Java 21, GeckoLib 4.9.3).
Código sob GPL-3.0-only. Seis bichos são adaptados do Cobblemon, sob CC BY-NC 3.0 (uso não comercial); o lobo, a espada e o escudo são nossos.
Autores, licenças e mudanças em [CREDITOS.md](CREDITOS.md). Os sons são os do próprio Minecraft.

## Os bichos
| id | Nome | Papel | Come |
|---|---|---|---|
| `serrano` | Serrano, cão da serra de juba branca | montaria que salta mais | carne e osso |
| `braseiro` | Braseiro, mastim laranja de pelo farto | montaria mais resistente | carne e osso |
| `leque` | Leque, raposa dourada de nove caudas | montaria mais rápida | carne e osso |
| `lilas` | Lilás, gata lilás com uma gema na testa | companhia | peixe |
| `vagalume` | Vagalume, cãozinho preto de anéis que brilham | companhia | carne e osso |
| `pimenta` | Pimenta, gatinha preta e vermelha | companhia | peixe |
| `alvorada` | Alvorada, lobo branco com um disco de fogo nas costas | guardião | carne e osso |

Os nomes vistos no jogo são provisórios: ficam só em `NAMES`, no `arte/gerar.py`, que grava os arquivos de idioma. Trocar ali não mexe nos ids.

## Como funciona
- **Domar, curar, criar**: a comida doma por sorte, cura e gera filhote. Clique do dono senta e levanta. Corante pinta a coleira.
- **Montarias**: levam sela. Selada, o clique monta e agachar com clique senta; tesoura tira a sela.
- **Guardião**: o disco solta espadas em quem ataca o dono e abre um escudo no golpe, com recarga. Poupa o dono, os bichos dele e
  o time do FTB Teams, que é opcional. As espadas e o escudo são entidades, por isso todos em volta veem.
- **Nascimento**: biomas em `tags/worldgen/biome/nasce`, peso em `neoforge/biome_modifier`, raridade em `config/soberania_companheiros-common.toml`.
- **Comando** (nível 2): `/companheiros ver <bichos>`, `/companheiros ataque <guardião> [alvo]`, `/companheiros escudo <guardião> [protegido]`.
- **NBT** para testes: `Owner`, `Sitting`, `Age` (do jogo), `Selado`, `CorDaColeira`, `RecargaDasEspadas`, `RecargaDoEscudo`.

## Arte
`arte/cobblemon` guarda os originais, `arte/adaptados.py` os transforma nos seis bichos e `arte/alvorada.py` descreve o lobo, a espada e o escudo.
`python3.12 -I arte/gerar.py` grava os recursos e mostra escala, passo e assento para o `Species.java`.
`python3.12 -I arte/desenhar.py <pasta> [bichos]` desenha tudo sem o jogo (precisa do numpy).

## Compilar
Usa os jars de `../bridge/libs` (ver `bridge/README.md`). `sh gradlew build`; o jar sai em `build/libs`.
