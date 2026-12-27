# Quests: fonte por capítulo

Um arquivo TOML por capítulo. `tools/gerar_quests.py` gera o SNBT e o lang; `tools/validar_quests.py` confere. Nunca edite o SNBT gerado nem copie quest da instância do jogo.
As Eras 0 e I e a Grande Sábia ainda são SNBT escrito à mão (texto, tarefas e prêmios); grupo, ordem, título, quadros e formas delas estão em `a_mao/mapa.toml`, e o gerador aplica. Os nomes delas para `depende` estão em `externas.json`.

Grupos, na ordem da barra lateral: `comeco`, `eras`, `evolucao`, `reino`, `ferro`, `mana`, `mundo`. Nome e cor ficam em `GRUPOS`, no gerador.

```toml
titulo = "Create — engrenagens e trens"   # "Nome — o que tem dentro", até 31 letras; em capítulo de mod, o nome do mod aparece
dica = "Eixos, prensas, esteiras e trens."  # uma ou duas frases curtas: aparecem ao parar o mouse no capítulo
grupo = "ferro"
icone = "create:cogwheel"
ordem = 1                    # lugar dentro do grupo, sem repetir
prefixo = "20"               # 2 dígitos hexadecimais, um por capítulo, nunca muda
era = 1                      # era em que o capítulo abre; o validador avisa se pedir componente de era posterior
modo = "flexible"            # opcional; capítulos de mod usam flexible, história não usa
laterais = "texto"           # opcional; dependência de outro ramo vira "Veja antes: …" no texto, em vez de linha cruzando a tela

[[q]]
nome = "liga"                # curto, sem acento, NUNCA muda depois de publicado (é a chave do id)
ramo = "Primeiros passos"    # cada ramo é um quadro com nome na página
titulo = "Liga de andesito"
sub = "Nem tudo que brilha é ferro"
texto = [
  "O que fazer.",
  "",
  "Por que importa ao reino, ou para onde vai depois.",
  "",
  "&7Dica: detalhe prático.&r",
]
depende = ["era0:liga_andesito"]   # nome do mesmo capítulo, "capitulo:nome" ou nome de externas.json
tarefas = ["item create:andesite_alloy 16"]
premios = ["xp 50", "item minecolonies:blockhutsawmill"]
# opcionais: minimo = 2 (quantas dependências bastam), icone = "mod:item" (use sempre em tarefa de marcar),
# papel = "abertura|marco|fim|opcional" (dá a forma; a primeira quest já é abertura e a opcional já é losango), cartao = "Nome" (outro quadro, sem mexer no ramo),
# opcional = true, escondida = true (só aparece com as dependências completas), so_quando_abrir = true, sem_receita = "de onde vem"
```

A posição é sempre calculada (`tools/quadros.py`): uma árvore por quadro, os quadros em fileiras, e `A Porta` no fim. Linha que sairia do quadro fica escondida e aparece ao passar o mouse. Os nomes dos quadros são imagens que o gerador desenha em `kubejs/assets/soberania/textures/gui/missoes`: junte as novas ao commit.

Tarefas: `item id [n]` (ter) · `consome id [n]` (entregar) · `avanco id` · `mata entidade [n]` · `dimensao id` · `bioma id` · `estrutura id` · `marcar Texto do botão` · `ep n` · `habilidade id [LEARNT|MASTERED]` · `raca id` · `guilda` · `desperta DEMON_LORD_SEED|DEMON_LORD|HERO_EGG|HERO|BLESSED|FINAL_RACE|ANY` · `espirito ELEMENTO|UNIDENTIFIED LESSER|MEDIUM|GREATER|LORD` · `existencia SOUL|REPUTATION|… n` (alma conta de dez mil em dez mil: 1.000 = 10 milhões de pontos) · `exp_guilda n` · `contrato [f|e|d|c|b|a]` · `encomenda` (de anão). Com ` | Título` no fim, a tarefa ganha título próprio.
Prêmios: `xp n` (pontos, não níveis: 50 é uma quest comum, 100 uma de marco) · `item id [n]` · `ep n` · `trouxa` · `bolsa` · `dadiva` (tabelas sorteadas, só em marco).

Regras de texto: pt-BR, segunda pessoa, curto e direto, com humor seco; `&e` tecla ou ação, `&b` conceito, `&6` marco, `&7Dica: …&r` no fim; toda cor fecha com `&r`. Uma quest diz o que fazer, por que importa ao reino e para onde vai. Nada copiado de outro pack ou do guia do mod.
