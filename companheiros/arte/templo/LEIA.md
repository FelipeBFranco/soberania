# Templo do Okami

A ilha flutuante do Aether onde o Okami dorme. Tudo aqui é desenho nosso, feito por código, e vira dados do mod (nenhum Java).

| Arquivo | O que faz |
|---|---|
| `templo.py` | a planta: ilha, escadarias, pátios, arena, santuário, disco do sol, pontes, quedas |
| `formas.py` | as peças de construção: paleta, telhados, torii, lanternas, árvores, nuvens, lobos |
| `gerar_templo.py` | acende, corta em peças e escreve `structure/`, `worldgen/`, `tags/` e `loot_table/` do mod |
| `conferir_templo.py` | monta as peças gravadas como o jogo monta e testa tudo |
| `Vistas.java`, `cenas.txt` | desenham as fotos sem abrir o jogo |
| `comum.py`, `luzes.txt` | leitura de NBT, luz, caminhada |

```
python3 -I gerar_templo.py
python3 -I conferir_templo.py --mods <pasta de mods> --registro <registro_dump.json> [--altar <src/main/resources com o altar_do_sol>]
python3 -I gerar_templo.py --so-vistas --vistas /tmp/templo.schem
java -Xmx6g Vistas.java /tmp/templo.schem <saída> cenas.txt --mods <pasta de mods> --chao 34
```

## Medidas

- Planta de 200 x 144 x 200, em peças de 40 x 48 x 40. A camada 0 da planta fica em y 104: o relevo do Aether quase nunca chega lá.
- Arena: 49 blocos de diâmetro e 24 de altura livres, céu aberto. O `altar_do_sol` fica no centro exato, em (99, 67, 60) da planta, y 171 no mundo.
- O jogo desce a primeira peça 1 bloco; por isso `start_height` leva +1.
- Sorteio: `ESPACO` e `SEPARA` em `gerar_templo.py`, em chunks. Fica a mais de 12 chunks das masmorras de prata e de ouro.
- As peças só levam a água parada das bocas; `TempleWater` acorda essa água quando o pedaço nasce, e as quedas descem até achar terra.

Não edite os JSON nem os `.nbt` à mão: `gerar_templo.py` os reescreve.
