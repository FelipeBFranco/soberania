# Publicar no CurseForge

O pack leva um mod próprio, e o CurseForge recusa pack com mod que não esteja lá. Por isso são **duas publicações, nesta ordem**.
Os arquivos saem em `publicar/` (fora do git) com `python -I tools/preparar_publicacao.py`.

## 1. O mod (Soberania Bridge)
Em [authors.curseforge.com](https://authors.curseforge.com), com a sua conta: criar projeto → Minecraft → **Mods**.

| Campo | Valor |
|---|---|
| Nome | Soberania Bridge |
| Resumo e descrição | `publicar/1-mod/pagina.md` (o resumo é a segunda linha) |
| Ícone | `publicar/1-mod/icone.png` |
| Licença | GNU General Public License version 3 (GPLv3) |
| Arquivo | `soberania_bridge-*.jar`; Minecraft 1.21.1, NeoForge, Java 21, cliente e servidor |
| Dependências obrigatórias | MineColonies, Tensura: Reincarnated |

Enviar e esperar a aprovação. Depois, anotar o **ID do projeto** (na página do projeto) e o **ID do arquivo** (no endereço do arquivo).

## 2. O pack
1. Pôr o mod no `tools/curseforge-mapa.json`: `"soberania_bridge-X.Y.Z.jar": [projeto, arquivo]`, e rodar `python -I tools/preparar_publicacao.py`.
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
