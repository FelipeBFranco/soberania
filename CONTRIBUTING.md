# Como trabalhamos

Só a **`main`** é permanente, e ela está sempre funcionando. Todo o resto nasce dela, dura poucos dias e volta para ela.

## O caminho de uma mudança

1. **Branch curta**, a partir da `main` atualizada, com um assunto só:

   | Começo | Para | Exemplo |
   |---|---|---|
   | `feat/` | mod, item, receita ou mecânica nova | `feat/racas-dos-vassalos` |
   | `fix/` | conserto | `fix/skin-do-lobo` |
   | `update/` | versão nova de mod | `update/minecolonies` |
   | `docs/` | guia, páginas | `docs/guia-do-jogador` |
   | `chore/` | ferramentas e organização | `chore/checagem-automatica` |

2. **Commits** pequenos, com o mesmo começo: `feat: ...`, `fix(bridge): ...`.
3. **Pull request** para a `main`, dizendo o que muda, como foi testado e o que ficou sem teste.
4. A checagem **validar** precisa passar. Para rodar antes: `python -I tools/validar_pack.py`.
5. Juntar com **merge commit**. O GitHub apaga a branch sozinho.

Mudou `config/`, `kubejs/` ou `mods/`? Rode `packwiz refresh` antes do commit.

## Versões

Versão é **tag**, não branch. A tag sai sempre da `main`, depois do merge.

- `v0.15.0`: versão normal. Conteúdo novo sobe o número do meio; conserto sobe o último (`v0.15.1`).
- `v0.15.0-beta.1`: algo arriscado, para testar antes. Sai como *pre-release* no GitHub. Aprovada, vira `v0.15.0`.
- `bridge-v0.3.0` e `companheiros-v0.2.0`: versões dos mods próprios, que ficam em `bridge/` e `companheiros/`. Saem com
  `sh tools/publicar_mod.sh <bridge|companheiros> "notas"`, antes do pull request que os põe no pack.

Conserto urgente segue o mesmo caminho: `fix/` a partir da `main` e versão nova.

## Arte e som de fora

Só entra o que a licença deixa, sempre com crédito. Os modelos do Cobblemon, em `companheiros/`, são de **uso não comercial**: enquanto estiverem
aqui, nada no projeto pode render dinheiro. `tools/mods_proprios.py` barra o jar, o zip e as páginas que saírem sem o crédito e a licença.

## Quem é de fora

Faça um *fork*, crie a branch nele e abra o pull request para a `main` daqui.
