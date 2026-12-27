# Lojas da capital

O que cada morador vende e compra é dado: `config/openloader/packs/soberania-data/data/soberania/shops/<id do morador>.json`. Não edite à mão: os arquivos saem daqui.

- `catalogo.py`: quem vende o quê, em que grupo; quem compra o quê; a bolsa diária de cada comprador; piso de venda de alguns itens; `COMO`, o valor por semelhança do que a economia não avaliou.
- `../economia/valores.csv`: a tabela única de valores (frente da economia). `extras.csv`: valores que vieram do cálculo dela e não estão na tabela.
- `compradores_de_fora.json`: o que anões e aldeões pagam e cobram.
- `montar_lojas.py`: junta tudo e escreve as lojas.
- `conferir_voltas.py`: procura lucro sem trabalho, comprando pronto e vendendo depois de até 4 receitas. Precisa do despejo de receitas (`sonda_receitas.js`, posto em `kubejs/server_scripts` de um servidor de teste).
- `tetos.json`: até quanto a capital paga pelo que daria lucro. Sai do conferidor.

Mudou um valor, um item ou um mod:

    python3 -I tools/comercio/montar_lojas.py
    python3 -I tools/comercio/conferir_voltas.py receitas_dump.json 4 40 --tetos

Repita os dois até o conferidor dizer "0 voltas com lucro em que a capital paga".

No arquivo da loja: `price` é em bronzes e vale o lote; em `sells`, `quota` é quantos lotes cada jogador leva por dia; em `buys`, é quantos lotes cabem em cada degrau de preço (100, 70 e 40 por cento). `purse` é o máximo de bronzes que o comprador paga a cada jogador por dia. A escada de preço está em `npc/shop/Prices.java`.
