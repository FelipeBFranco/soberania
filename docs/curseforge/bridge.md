<!-- Página do mod Soberania Bridge no CurseForge (cole em modo Markdown, sem este comentário). -->
<!-- Summary: Turns your named Tensura monsters into MineColonies citizens that keep their look, EP and skills. -->

# Soberania Bridge

Connects **Tensura: Reincarnated** and **MineColonies**: a monster you named can swear vassalage and become a citizen of your colony, without turning into a generic villager. Written for the modpack *Soberania: Ferro e Mana*.

## What it does

- **Oath of vassalage.** Use the Seal of Vassalage on a named Tensura subordinate of yours, inside your own colony, with a built Tavern. It becomes a Tavern visitor with its own name, and you can hire it like any other.
- **Keeps its look.** The citizen is drawn as the original monster, with the citizen's pose, walking animation and equipment.
- **Keeps its soul.** EP, magicules, aura and every skill (with mastery) move to the citizen. Passive skills work on its new body. Active skills are kept but not used in combat yet.
- **Better stats for stronger monsters.** Citizen skills, health and damage are derived from its EP, race and skills.
- **Vassal sheet.** Use the Seal on a vassal citizen to read name, race, class, EP and skills in chat. The Seal is not consumed.
- **Truce.** Colony guards do not attack Tensura subordinates owned by a member of the colony.

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.264 or newer
- MineColonies 1.1.1448 or newer (and its dependencies)
- Tensura: Reincarnated 2.0.1.4 or newer (and its dependencies)

Install it on both client and server.

## Using it outside the modpack

The mod looks for an item with the id `soberania:selo_de_vassalagem`. The modpack registers it with KubeJS, so outside the pack you need KubeJS and this script in `kubejs/startup_scripts/`:

```js
StartupEvents.registry('item', event => {
  event.create('soberania:selo_de_vassalagem')
    .displayName('Seal of Vassalage')
    .texture('minecraft:item/name_tag')
    .maxStackSize(16)
})
```

Add a recipe of your choice. In-game messages are in Brazilian Portuguese only for now.

---

**Em português:** liga o Tensura: Reincarnated ao MineColonies. O monstro que você nomeou jura vassalagem e vira cidadão da sua colônia, com a própria aparência, EP e habilidades. Feito para o modpack *Soberania: Ferro e Mana*; fora dele, é preciso registrar o Selo com o KubeJS, como no exemplo acima.

License: GPL-3.0-only. [Source code and issue tracker](https://github.com/FelipeBFranco/soberania/tree/main/bridge)
