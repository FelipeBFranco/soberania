// Uso: copiar para kubejs/server_scripts/zz_oficios.js SÓ no servidor de teste. Cria uma colônia com Ferreiro e Encantador, sobe o nível
// e confere que eles aprendem as receitas das travas v2, trocam pela melhor no nível certo e fabricam de fato (gastam e entregam).
ServerEvents.loaded(event => {
  const BP = Java.loadClass('net.minecraft.core.BlockPos'), GP = Java.loadClass('com.mojang.authlib.GameProfile'), UU = Java.loadClass('java.util.UUID')
  const HD = Java.loadClass('net.neoforged.neoforge.items.ItemStackHandler'), CM = Java.loadClass('com.minecolonies.core.colony.buildings.modules.AbstractCraftingBuildingModule')
  let server = event.server, level = server.overworld(), API = Java.loadClass('com.minecolonies.api.IMinecoloniesAPI').getInstance()
  let fake = Java.loadClass('net.neoforged.neoforge.common.util.FakePlayerFactory').get(level, new GP(UU.fromString('22222222-2222-3333-4444-555555555555'), 'Oficio'))
  let c = new BP(600, level.getHeight(Java.loadClass('net.minecraft.world.level.levelgen.Heightmap$Types').MOTION_BLOCKING, 600, 600), 600)
  level.getChunk(c); fake.setPos(c.getX(), c.getY(), c.getZ())
  let col = API.getColonyManager().createColony(level, c, fake, 'Oficios', 'Medieval Oak'), falhas = 0
  let diz = (certo, t) => { if (certo) console.info('[oficios] OK ' + t); else { falhas++; console.error('[oficios] FALHA ' + t) } }
  let testa = (cabana, dx, item, insumos, esperado) => {
    let pos = c.offset(dx, 0, 6)
    level.setBlockAndUpdate(pos, Block.getBlock(cabana).defaultBlockState())
    let b = col.getServerBuildingManager().addNewBuilding(level.getBlockEntity(pos), level)
    Object.keys(esperado).forEach(n => {
      try {
        b.setBuildingLevel(Number(n))
        let achei = []
        b.getModules().iterator().forEachRemaining(m => {
          if (!(m instanceof CM)) return
          m.checkForWorkerSpecificRecipes()
          m.getRecipes().iterator().forEachRemaining(t => { let r = API.getColonyManager().getRecipeManager().getRecipes().get(t); if (r && String(r.getPrimaryOutput().id) == item) achei.push(r) })
        })
        let qtd = achei.map(r => Number(r.getPrimaryOutput().count))
        if (esperado[n] == 0) { diz(achei.length == 0, `${cabana} nível ${n}: ainda não sabe fazer`); return }
        let h = new HD(); h.setSize(9); insumos.forEach((x, i) => h.setStackInSlot(i, Item.of(x[0], x[1])))
        let fez = achei.length > 0 && achei[0]['fullFillRecipe(net.minecraft.world.level.Level,net.neoforged.neoforge.items.IItemHandler[])'](level, [h]), sobrou = []
        for (let i = 0; i < 9; i++) { let s = h.getStackInSlot(i); if (!s.isEmpty()) sobrou.push(`${s.count}x ${s.id}`) }
        diz(qtd.length == 1 && qtd[0] == esperado[n] && fez && sobrou.join() == `${esperado[n]}x ${item}`, `${cabana} nível ${n}: receitas ${qtd}, fabricou=${fez}, no baú: ${sobrou}`)
      } catch (e) { diz(false, `${cabana} nível ${n}: ${e}`) }
    })
  }
  testa('minecolonies:blockhutblacksmith', -6, 'soberania:peca_de_mestre', [['minecraft:iron_ingot', 4], ['create:andesite_alloy', 2]], { 1: 2, 2: 2, 3: 4, 5: 4 })
  testa('minecolonies:blockhutenchanter', 6, 'soberania:sigilo_arcano', [['minecraft:paper', 2], ['minecraft:lapis_lazuli', 2], ['ars_nouveau:source_gem', 1]], { 1: 0, 2: 2, 3: 2, 4: 4, 5: 4 })
  console.info(`[oficios] FIM falhas=${falhas}`)
})
