// Uso: copiar para kubejs/server_scripts/zz_registro.js SÓ no servidor de teste. Despeja itens, criaturas, estruturas, biomas, dimensões
// e avanços do jogo carregado em kubejs/registro_dump.json, para tools/validar_quests.py. Rodar junto com tools/sonda_travas.js.
ServerEvents.loaded(event => {
  let server = event.server, reg = server.registryAccess(), fora = {}
  let R = Java.loadClass('net.minecraft.core.registries.Registries'), B = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  let lista = (nome, r) => { let l = []; r.keySet().iterator().forEachRemaining(k => l.push(String(k))); fora[nome] = l.sort(); console.info(`[registro] ${nome}: ${l.length}`) }
  lista('item', B.ITEM); lista('entity', B.ENTITY_TYPE); lista('structure', reg.registryOrThrow(R.STRUCTURE)); lista('biome', reg.registryOrThrow(R.BIOME))
  let d = []; server.levelKeys().iterator().forEachRemaining(k => d.push(String(k.location()))); fora.dimension = d.sort()
  let adv = []
  server.getAdvancements().getAllAdvancements().iterator().forEachRemaining(h => {
    let id = String(h.id()), t = '', ds = ''
    if (id.indexOf(':recipes/') >= 0) return
    try { let i = h.value().display().get(); t = String(i.getTitle().getString()); ds = String(i.getDescription().getString()) } catch (e) {}
    adv.push([id, t, ds])
  })
  fora.advancement = adv
  JsonIO.write('kubejs/registro_dump.json', fora)
  console.info(`[registro] FIM avanços=${adv.length}`)
})
