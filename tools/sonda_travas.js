// Uso: copiar para kubejs/server_scripts/zz_travas.js SÓ no servidor de teste. Confere as travas v2: receita nova existe, a original
// sumiu, todo ingrediente resolve para algum item, e a colônia aprendeu os ofícios. Grava kubejs/travas_dump.json para tools/checar_travas.py.
ServerEvents.loaded(event => {
  let server = event.server, reg = server.registryAccess(), ok = 0, ruim = 0
  let diz = (certo, txt) => { if (certo) { ok++; console.info('[travas] OK ' + txt) } else { ruim++; console.error('[travas] FALHA ' + txt) } }
  let porSaida = {}, dump = [], ids = {}
  server.recipeManager.getRecipes().iterator().forEachRemaining(h => {
    let id = String(h.id()), saida = '', ings = []
    ids[id] = true
    try { saida = String(h.value().getResultItem(reg).id) } catch (e) {}
    try { h.value().getIngredients().iterator().forEachRemaining(i => { if (!i.isEmpty()) ings.push(i.itemIds.toArray().map(x => String(x))) }) } catch (e) {}
    if (!porSaida[saida]) porSaida[saida] = []
    porSaida[saida].push(id)
    dump.push([id, String(h.value().getType()), saida, ings])
    if (id.startsWith('soberania:')) diz(ings.length > 0 && ings.every(l => l.length > 0), `${id} → ${saida} com ${ings.length} ingredientes`)
  })
  ;['create:brass_hand', 'mekanism:metallurgic_infuser', 'mekanismgenerators:fusion_reactor_controller', 'mekanism:digital_miner', 'ars_nouveau:enchanting_apparatus',
    'irons_spellbooks:scroll_forge', 'irons_spellbooks:arcane_anvil', 'occultism:golden_sacrificial_bowl', 'minecolonies:blockhutalchemist', 'minecolonies:blockhutmysticalsite',
    'minecolonies:blockhutcombatacademy', 'soberania:peca_de_mestre', 'soberania:sigilo_arcano', 'soberania:coracao_do_reino'
  ].forEach(i => diz(porSaida[i] && porSaida[i].length == 1 && porSaida[i][0].startsWith('soberania:'), `${i} só pela receita nova: ${porSaida[i]}`))
  ;['ars_nouveau:apprentice_book_upgrade', 'ars_nouveau:archmage_book_upgrade'].forEach(i => diz(!ids[i], `original removida: ${i}`))
  diz(porSaida['ae2:controller'].slice().sort().join() == 'soberania:trava/controlador_me,soberania:trava/controlador_me_extra', `ae2:controller: ${porSaida['ae2:controller']}`)
  ;['soberania:peca_de_mestre', 'soberania:sigilo_arcano', 'soberania:coracao_do_reino', 'ae2:controller'].forEach(i => diz(Item.of(i).hasTag('twilightforest:banned_uncraftables'), `não desmonta: ${i}`))
  let CRM = Java.loadClass('com.minecolonies.core.colony.crafting.CustomRecipeManager').getInstance()
  ;[['blacksmith_crafting', 'peca_de_mestre'], ['enchanter_custom', 'sigilo_arcano']].forEach(p => {
    let achou = []
    CRM.getRecipes(p[0]).iterator().forEachRemaining(r => { if (String(r.getRecipeId()).startsWith('soberania:')) achou.push(`${r.getPrimaryOutput().count}x ${r.getPrimaryOutput().id} nível ${r.getMinBuildingLevel()}-${r.getMaxBuildingLevel()} com ${r.getInputs().size()} insumos`) })
    diz(achou.length == 2, `ofício ${p[0]}: ${achou.join(' | ')}`)
  })
  JsonIO.write('kubejs/travas_dump.json', { r: dump })
  console.info(`[travas] FIM ok=${ok} falhas=${ruim}`)
})
