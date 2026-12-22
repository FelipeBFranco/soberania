<p align="center"><img src="arte/banner.jpg" alt="Soberania: Ferro e Mana" width="100%"></p>

# Soberania: Ferro e Mana

**Você reencarna fraco, num mundo hostil. Termina com uma coroa.**

Modpack de Minecraft Java **1.21.1 / NeoForge**, todo em português do Brasil, para quem gosta de ver um lugar crescer.
Recrute gente, levante uma vila e transforme tudo em reino, enquanto o seu próprio poder evolui.

## O que você vai fazer

- **Governar um reino de verdade.** No MineColonies, cada morador tem casa, ofício e rotina. Você decide o que construir.
- **Dar nome a monstros, e fazer deles o seu povo.** Um goblin, um orc ou um lobo que recebe um nome pode jurar vassalagem.
  Ele se muda para a sua cidade com a **própria aparência** e leva junto as **habilidades** que tinha. Isso só existe aqui.
- **Evoluir como em Tensura.** Escolha uma raça, junte habilidades, enfrente chefes e desperte.
- **Encher o reino de ferro.** Rodas d'água e trens do Create, fábricas do Mekanism, a rede do Applied Energistics, e mais
  uma dúzia de famílias de máquinas: Ender IO, Modern Industrialization, PneumaticCraft, Oritech, até foguete do Ad Astra.
- **Encher o reino de mana.** Feitiços de Ars Nouveau e Iron's Spells, rituais de Occultism, bruxaria do Hexerei, as estrelas
  do Astral Sorcery.
- **Explorar.** Biomas novos, dimensões (Aether, Undergarden, Floresta do Crepúsculo, a Lua…), masmorras, dragões e chefes que
  cobram caro e pagam bem.

São quase 500 mods, costurados: metais unificados, máquinas que pedem peça de artesão da colônia, monstros com nível de poder.
Os pilares dependem uns dos outros: a oficina pede cristal mágico, a guarda pede metal, a universidade pede magia.

## Jogue

1. Baixe o `.zip` na aba **[Releases](https://github.com/FelipeBFranco/soberania/releases/latest)** (ou o `.mrpack`, para Modrinth App e Prism).
2. No CurseForge App: **Criar perfil personalizado → Importar**, e escolha o arquivo.
3. Reserve 12 GB de memória (10 se o PC tiver 16 GB) e abra o jogo.

O [guia do jogador](docs/guia-do-jogador.md) explica os primeiros passos, as teclas e a Grande Sábia.

## Estado

Em desenvolvimento, já jogável. O livro de missões cobre as Eras 0 e I. O balanceamento e as habilidades ativas dos vassalos vêm a seguir.
Faça cópia do seu mundo antes de atualizar.

## Como este repositório funciona

O pack é gerido com [packwiz](https://packwiz.infra.link/). Cada mod é um arquivo `mods/*.pw.toml` que aponta para o
Modrinth ou o CurseForge; nenhum `.jar` fica aqui.

```bash
# atualizar todos os mods para a última versão
packwiz update --all

# exportar para o CurseForge App e para Modrinth
packwiz curseforge export
packwiz modrinth export
```

Pastas:

- `mods/` — metadados dos mods.
- `config/` — configurações.
- `config/openloader/packs/tensura-pt-br/` — tradução PT-BR dos addons do Tensura, carregada automaticamente.
- `config/openloader/packs/soberania-pt-br/` — tradução PT-BR complementar (MineColonies, Structurize, Domum Ornamentum…).
- `docs/` — guias para os jogadores.
- `arte/` — capa, logo e ícone do pack, com os scripts que os geram.
- `bridge/` — código do mod próprio do pack (Soberania Bridge, GPL-3.0).

## Política de versões

Sempre a última versão de cada mod disponível para NeoForge 1.21.1. Atualizações são testadas no servidor antes de
irem para uma release.

## Créditos de arte

As telas do Livro da Soberania partem das texturas do [Modonomicon](https://github.com/klikli-dev/modonomicon) (klikli-dev, Patchouli e Arcana), recoloridas e modificadas, sob a licença [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/deed.pt-br).
