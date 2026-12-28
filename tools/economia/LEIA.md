# Economia: quanto vale cada item

`valores.csv` é a tabela única: loja, compra da capital, baús e prêmios de missão usam os mesmos números. É gerada; não edite à mão.

| Coluna | O que é |
|---|---|
| `id`, `mod`, `categoria`, `assunto` | o item e o tema (para casar missão, vendedor ou masmorra com ele) |
| `camada` | 1 começo, 2 meio, 3 fim, 4 auge |
| `valor` | valor justo de **uma** unidade, em moedas de bronze (10 bronzes = 1 prata, 250 = 1 ouro, 2.500 = 1 ouro estelar) |
| `loja` | preço sugerido de venda ao jogador (vazio: não vender) |
| `compra` | preço sugerido que a capital paga (vazio: não comprar). Quanto mais automática a produção, menor |
| `teto_dia` | quantos bronzes por dia e por jogador a capital aceita pagar por aquele item |
| `infinito` | dá para produzir sem fim? `nao` ou as formas, juntas por `+`: `mystical`, `mystical agradditions`, `abelhas`, `laser`, `mineradora`, `monstros`, `plantio`, `feito de infinito` |
| `onde` | `loja`, `compra`, `bau`, `missao`, juntos por `+`; `nunca` = não dar nem vender |
| `trava` | `e trava`: porta do reino, nunca de graça; `contem trava`: leva uma dentro, só na loja |
| `origem` | `ancora` (valor posto à mão) ou a receita de onde saiu a conta |
| `pilha` | tamanho máximo da pilha |
| `dado` | `sim`: só presta com um componente dentro (magia, arte, encantamento). Dar o id puro entrega um item vazio; os modelos prontos estão em `[especial]` de `baus.toml` |
| `anao` | quanto os anões do Tensura já pagam por ele; a `loja` nunca fica abaixo disso |

Item barato: junte unidades até o preço dar moeda inteira (trigo a 0,04 vira 64 por 2 ou 3 bronzes). Prêmio de missão: some `valor × quantidade`; sugestão por missão comum: camada 1 de 8 a 30, camada 2 de 40 a 150, camada 3 de 200 a 600, camada 4 de 1.000 a 3.000; marco, três vezes isso.

## Mudar
- Matéria-prima ou coisa sem receita: `ancoras.toml`. Item novo na tabela, camada ou lugar: `itens.toml`.
- Gerar de novo: `python -I valores.py <pasta economia/ do servidor de teste>`. Acusa id que não existe, item que o Almost Unified troca, item sem valor e receita que daria lucro comprando na loja e vendendo à capital. `--raiz` mostra a matéria-prima que falta; `--explica id,id` mostra a conta.
- A pasta `economia/` vem da sonda: `simulador/montar.sh <servidor>` compila o mod de teste e `simulador/rodar.sh <servidor> <saída> "economia dump"` despeja itens, receitas, tags e loot do jogo carregado. Só no servidor de teste, nunca no pack.

# Baús das masmorras

O pack **soma** recompensa ao que cada mod já põe no baú; e tira só o lixo (abaixo). Tudo é dado (`data/soberania/loot_table/baus` e `loot_modifiers/baus` do datapack `soberania-data`), gerado de `baus.toml`: não edite os JSON à mão.

| Faixa | Lugares | Soma média por baú |
|---|---|---|
| 1 simples | ruínas, acampamentos, vilas de goblins | 30 bronzes (barril e mantimento: 12) |
| 2 média | masmorra comum, mina, templo, Nether pequeno | 95 |
| 3 difícil | tesouro de forte e de navio, bastião, fortaleza, covil de dragão, dimensões | 280 |
| 4 colossal | cidade antiga, End, torres de mago do Tensura, chefes | 890 |

- **Masmorra nova**: uma linha `[[lugar]]` com `faixa`, `tema` e as tabelas (aceita `*`; a primeira que casa vale) e rodar `python -I gerar_baus.py <pasta economia/>`. Tabela de mod ausente pode ficar escrita. `--lista` mostra os baús ainda sem faixa.
- **Mais farto ou mais magro**: os números de `[faixa.N]`. Tirar tudo de uma faixa: apague os `[[lugar]]` dela.
- **Item novo no tema**: id ou `categoria:assunto[:camada]` da tabela de valores. O gerador escolhe a quantidade e a raridade para o sorteio valer o alvo da faixa.
- **Fora de propósito**: cofres de provação (o pack os deixa repetir e virariam fazenda), geradores, vasos, casas de vila e o Templo do Okami.
- **Medir**: `economia simular 2000` no servidor de teste, antes e depois, e `comparar.py`.
- **Baú que transborda**: o jogo joga fora o que passa de 27 pilhas. Os que já vinham quase cheios estão em `[enxutos]` e ganham menos pilhas, mais valiosas. Os de `[herda]` já copiam o baú do jogo base (Repurposed Structures) e não recebem de novo. A coluna `transborda` da medição mostra quem precisa entrar nessas listas.

# Lixo dos baús

Carne podre, sementes e mudas comuns, folha, flor, pedra, graveto, tigela, garrafa vazia e equipamento fraco sem encanto **não saem mais de baú nenhum**, de mod nenhum. A régua: alguém guardaria isto no baú de casa? Na dúvida, fica (teia, linha, osso, pólvora, pérola, papel e livro ficam).

- **A lista** está em `[lixo]` de `baus.toml` e aceita `#etiqueta`. Por causa de `#c:seeds`, `#minecraft:saplings` e parecidas, mod novo já entra filtrado. Semente ou muda que serve a magia, máquina ou missão: ponha em `guarda`.
- **Colheita crua** (trigo, batata, cenoura) fica em despensa e casa, e sai da faixa 2 em diante (`da_faixa_2`).
- **Como funciona**: o bridge (`loot/ChestCleaner`) age quando um recipiente é enchido por uma tabela, depois de todos os modificadores de saque. Bicho, pesca, bloco quebrado, ejetor e vaso não passam por ali. O baú com itens escritos no arquivo da estrutura é limpo uma vez, quando o arquivo é lido.
- **O que entra no lugar**: uma pilha do tema e da faixa (`soberania:baus/troca/*`), até `trocas` por baú, cada uma valendo `troca_vale` da faixa. O resto do lixo só sai, o que dá folga a baú que transborda. Baú sem faixa usa o tema `geral`.
- **Semente que só existia em baú** (48 do Herbs and Harvest): o Mercado do Farming for Blockheads vende, a 1 esmeralda (`so_no_mercado`).
- **Desligar**: apague `data/soberania/limpeza_de_baus/padrao.json`.
- **Ver de verdade**: `economia gerar <estruturas>` ergue estruturas num mundo plano de teste; `economia abrir 6` abre até 6 baús de cada uma pelo Lootr e escreve o que veio em `abertos.jsonl`.
