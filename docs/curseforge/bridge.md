<!-- Página do mod Soberania Bridge no CurseForge (cole em modo Markdown, sem este comentário). O parágrafo em inglês no topo é exigência do site. -->
<!-- Summary: Turns your named Tensura monsters into MineColonies citizens that keep their look, EP and skills. -->

# Soberania Bridge

> **English:** connects Tensura: Reincarnated and MineColonies. Use the Seal of Vassalage on a Tensura subordinate you named, inside your own colony with a built Tavern, and it becomes a citizen that keeps its look, EP and skills. Colony guards also stop attacking Tensura subordinates owned by colony members. Written for the Brazilian modpack *Soberania: Ferro e Mana*. Outside the pack, the Seal item must be registered with KubeJS (script below). In-game messages are in Brazilian Portuguese only.

Liga o **Tensura: Reincarnated** ao **MineColonies**: o monstro que você nomeou jura vassalagem e vira cidadão da sua colônia, sem virar um aldeão qualquer. Feito para o modpack *Soberania: Ferro e Mana*.

## O que faz

- **Juramento de vassalagem.** Use o Selo de Vassalagem num súdito seu do Tensura que já tenha nome, dentro da sua colônia e com a Taverna construída. Ele vira visitante da Taverna, com o próprio nome, e você o contrata como qualquer outro.
- **Mantém a aparência.** O cidadão aparece como o monstro original, com a pose, o andar e o equipamento de cidadão.
- **Mantém a alma.** EP, magículas, aura e todas as habilidades (com a maestria) vão junto. As passivas funcionam no corpo novo. As ativas ficam guardadas, mas ainda não são usadas em combate.
- **Monstro mais forte, cidadão melhor.** Aptidões, vida e dano saem do EP, da raça e das habilidades.
- **Ficha do vassalo.** Use o Selo num cidadão vassalo para ver nome, raça, classe, EP e habilidades no chat. O Selo não é gasto.
- **Trégua.** Os guardas da colônia não atacam súditos do Tensura que pertencem a membros dela.
- **Domador das Sombras.** Habilidade única do Tensura: cada criatura que você mata vira sombra, e você invoca as que escolher para lutar ao seu lado.
- **Metais do reino.** Três metais em níveis, com ferramentas, armaduras de poderes próprios, o Paxel e o Cetro da Coroa. As receitas ficam no modpack.
- **Adaptabilidade.** Dá à habilidade única do More Skills uma roda que aprende golpes e lugares, e absorve parte da força de quem você mata.
- **Capital viva.** Moradores que conversam, feira que compra e vende, contratos e um painel com o serviço aceito.

## Requisitos

- Minecraft 1.21.1 e NeoForge 21.1.264 ou mais novo
- MineColonies 1.1.1448 ou mais novo (e o que ele exige)
- Tensura: Reincarnated 2.0.1.4 ou mais novo (e o que ele exige)

Instale no cliente e no servidor.

## Usar fora do modpack

O mod procura um item com o id `soberania:selo_de_vassalagem`, que o modpack registra com o KubeJS. Fora dele, instale o KubeJS e ponha este script em `kubejs/startup_scripts/`:

```js
StartupEvents.registry('item', event => {
  event.create('soberania:selo_de_vassalagem')
    .displayName('Selo de Vassalagem')
    .texture('minecraft:item/name_tag')
    .maxStackSize(16)
})
```

Depois, crie a receita que quiser.

---

Sons do Domador das Sombras: montados a partir de gravações em domínio público (CC0) do OpenGameArt, [CC0 Deep Monster Roar](https://opengameart.org/content/cc0-deep-monster-roar) e [Horror Hit Soundpack 1](https://opengameart.org/content/horror-hit-soundpack-1).

Licença: GPL-3.0-only. [Código-fonte e aviso de problemas](https://github.com/FelipeBFranco/soberania/tree/main/bridge)
