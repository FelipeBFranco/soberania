// Uso: copiar para kubejs/server_scripts/zz_receitas.js SÓ no servidor de teste. Despeja todas as receitas do jogo carregado, inteiras e com
// quantidades, as etiquetas de item e o tamanho da pilha de cada item em kubejs/receitas_dump.json, para tools/comercio/conferir_voltas.py.
ServerEvents.loaded(event => {
  let server = event.server, reg = server.registryAccess()
  let Recipe = Java.loadClass('net.minecraft.world.item.crafting.Recipe'), Json = Java.loadClass('com.mojang.serialization.JsonOps')
  let R = Java.loadClass('net.minecraft.core.registries.Registries'), B = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  let ops = reg.createSerializationContext(Json.INSTANCE), receitas = [], falhas = []
  server.recipeManager.getRecipes().iterator().forEachRemaining(h => {
    let id = String(h.id())
    try { receitas.push([id, String(Recipe.CODEC.encodeStart(ops, h.value()).getOrThrow())]) } catch (e) { falhas.push([id, String(e).substring(0, 160)]) }
  })
  let tags = {}
  reg.registryOrThrow(R.ITEM).getTags().iterator().forEachRemaining(p => {
    let l = []
    p.getSecond().iterator().forEachRemaining(i => l.push(String(B.ITEM.getKey(i.value()))))
    tags[String(p.getFirst().location())] = l
  })
  let pilha = {}
  B.ITEM.iterator().forEachRemaining(i => { pilha[String(B.ITEM.getKey(i))] = i.getDefaultMaxStackSize() })
  JsonIO.write('kubejs/receitas_dump.json', { receitas: receitas, falhas: falhas, tags: tags, pilha: pilha })
  console.info(`[receitas] FIM receitas=${receitas.length} falhas=${falhas.length} etiquetas=${Object.keys(tags).length}`)
})
