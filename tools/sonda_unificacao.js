// Uso: copiar para kubejs/server_scripts/zz_unificacao.js SÓ no servidor de teste. Confere a unificação de materiais:
// nenhuma receita deve produzir a versão escondida de um metal, e só uma fonte de cada minério deve nascer no mundo.
ServerEvents.loaded(event => {
  let server = event.server, reg = server.registryAccess()
  let escondidos = ['immersiveengineering:ingot_lead', 'immersiveengineering:ingot_uranium', 'immersiveengineering:ingot_steel', 'immersiveengineering:ingot_silver',
    'occultism:silver_ingot', 'immersiveengineering:dust_iron', 'occultism:iron_dust', 'immersiveengineering:plate_iron', 'occultism:silver_dust']
  let conta = {}
  escondidos.forEach(i => { conta[i] = [] })
  server.recipeManager.getRecipes().iterator().forEachRemaining(h => {
    try { let r = String(h.value().getResultItem(reg).id); if (conta[r]) conta[r].push(String(h.id())) } catch (e) {}
  })
  escondidos.forEach(i => console.info(`[unif] receitas que dão ${i}: ${conta[i].length} ${conta[i].slice(0, 4).join(' ')}`))
  ;['c:ingots/silver', 'c:ores/silver', 'c:ingots/steel'].forEach(t => console.info(`[unif] #${t}: ${Ingredient.of('#' + t).itemIds}`))
  let Reg = Java.loadClass('net.minecraft.core.registries.Registries'), RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
  let nomes = [], feitas = reg.registryOrThrow(Reg.PLACED_FEATURE)
  reg.registryOrThrow(Reg.BIOME).get(RL.parse('minecraft:plains')).getGenerationSettings().features().forEach(hs => hs.forEach(h => {
    let n = String(feitas.getKey(h.value())); if (/lead|silver|uranium/.test(n)) nomes.push(n) }))
  console.info(`[unif] minérios nas planícies: ${nomes.join(', ')}`)
})
