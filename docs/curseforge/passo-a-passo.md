# Publicar no CurseForge

O pack leva dois mods próprios, e o CurseForge recusa pack com mod que não esteja lá. Por isso são **três publicações, nesta ordem**: os dois mods e o pack.
Os arquivos saem em `publicar/` (fora do git) com `python -I tools/preparar_publicacao.py`.

## Antes de tudo: nada pode render dinheiro
Os modelos dos bichos são do Cobblemon, de **uso não comercial**. Vale para os dois mods e para o pack:
- **Programa de recompensas (Rewards Program):** a conta não pode estar participando. Ele é por conta, não achamos opção por projeto. Entrar ou sair é no Authors Console.
- **Doação:** deixar vazio todo campo de doação ou apoio dos projetos, e não pôr link de Patreon, Ko-fi, Pix ou parecido na descrição.
- **Servidor:** não cobrar entrada, vaga, item nem vantagem.
- O crédito da descrição não pode ser cortado. `python -I tools/validar_pack.py` confere as páginas daqui; no site, conferir com os olhos.

## 1. Os mods

### Soberania Bridge
Em [authors.curseforge.com](https://authors.curseforge.com), com a sua conta: criar projeto → Minecraft → **Mods**.

| Campo | Valor |
|---|---|
| Nome | Soberania Bridge |
| Resumo e descrição | `publicar/1-mod/pagina.md` (o resumo é a segunda linha) |
| Ícone | `publicar/1-mod/icone.png` |
| Licença | GNU General Public License version 3 (GPLv3) |
| Arquivo | `soberania_bridge-*.jar`; Minecraft 1.21.1, NeoForge, Java 21, cliente e servidor |
| Dependências obrigatórias | MineColonies, Tensura: Reincarnated |

### Soberania Companheiros
| Campo | Valor |
|---|---|
| Nome | Soberania Companheiros |
| Resumo e descrição | `publicar/1-mod-companheiros/pagina.md` (o resumo é a segunda linha) |
| Ícone | `publicar/1-mod-companheiros/icone.png` |
| Licença | Se houver opção de licença própria (*Custom*), escolher essa e colar a seção "Créditos e licenças" da página: GPL-3.0 no código, CC BY-NC 3.0 nos modelos |
| Arquivo | `soberania_companheiros-*.jar`; Minecraft 1.21.1, NeoForge, Java 21, cliente e servidor |
| Dependência obrigatória | GeckoLib |

Enviar os dois e esperar a aprovação. Depois, anotar de cada um o **ID do projeto** (na página do projeto) e o **ID do arquivo** (no endereço do arquivo).

## 2. O pack
1. Pôr os dois mods no `tools/curseforge-mapa.json`: `"soberania_bridge-X.Y.Z.jar": [projeto, arquivo]` e o mesmo para o `soberania_companheiros`, e rodar `python -I tools/preparar_publicacao.py`.
   Ele não pode mais avisar "FORA DO CURSEFORGE".
2. No CurseForge App: criar perfil → **Importar** → `publicar/2-pack/soberania-*-curseforge.zip`. Abrir o jogo uma vez para conferir.
3. No perfil importado: três pontos → **Share Profile** → exportar `.zip`, marcando `mods`, `config` e `kubejs` (sem `mods`, a lista de mods sai vazia). É **esse** arquivo que sobe:
   a regra do site exige manifesto gerado pelo app, sem edição. Salvar com **outro nome**, para não cobrir o arquivo de origem.
   Só exportar depois que o **arquivo** do mod estiver Approved (não basta o projeto): antes disso o app o põe em `overrides/mods`, e o site recusa.
   Conferir com `python -I tools/conferir_exportacao.py <exportado> <origem>`; ele tem que terminar em "PODE SUBIR".
4. No site: criar projeto → Minecraft → **Modpacks**, nome **Soberania: Ferro e Mana**, com `publicar/2-pack/`: `pagina.md`, `icone.png` e as imagens de `galeria/`.

## Regras do site que já estão atendidas
- Resumo em inglês e um parágrafo em inglês no topo da descrição (o mínimo: o pack é brasileiro, o resto fica em português); ícone de 400×400 em PNG; aviso de que o shader das imagens não vem no pack.
- Nada de link para baixar arquivo fora do CurseForge.
- Todo arquivo novo precisa de changelog.

## Ponto de atenção: o nome
A regra do site pede nome em inglês, e o nosso fica em português por escolha. Se a moderação recusar por isso, **não apagar o projeto**:
trocar o nome para "Soberania: Iron and Mana" e reenviar. 
Se pedirem mais inglês na descrição, a versão completa nas duas línguas está no histórico do git (commit `653e648`).

Fontes: [formato e exigências do modpack](https://support.curseforge.com/support/solutions/articles/9000197908),
[regras de moderação](https://support.curseforge.com/en/support/solutions/articles/9000197279).
