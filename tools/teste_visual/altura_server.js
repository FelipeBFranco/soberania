// Teste de altura (só no ambiente de dev): alterna a altura aleatória do MineColonies e pede um print em cada estado.
// Vassalo tem que ficar igual nos dois prints; visitante comum tem que mudar (controle).
const A_MC = Java.loadClass('com.minecolonies.api.IMinecoloniesAPI')
const A_Tav = Java.loadClass('com.minecolonies.core.colony.buildings.modules.TavernBuildingModule')
global.altura.foto = null
let a_t0 = -1, a_fase = 0, a_marca = 0, a_atores = null
function a_civis(colony) { let r = []; let it = colony.getVisitorManager().getCivilianDataMap().values().iterator(); while (it.hasNext()) r.push(it.next()); return r }
ServerEvents.tick(event => {
  let server = event.server
  if (global.altura.fim || server.players.size() == 0) return
  let t = server.getTickCount()
  if (a_t0 < 0) { a_t0 = t; ;['gamerule doDaylightCycle false', 'gamerule doMobSpawning false', 'time set 6000', 'weather clear', 'tick unfreeze', 'gamemode creative @a'].forEach(c => server.runCommandSilent(c)) }
  if (t - a_t0 > 1100) { console.error('[altura] tempo esgotado na fase ' + a_fase); global.altura.fim = true; return }
  server.runCommandSilent('tp @a -10.5 -60 0.5 0 0')
  try {
    let colony = A_MC.getInstance().getColonyManager().getColonyByWorld(1, server.overworld())
    if (a_fase == 0) {
      let c = a_civis(colony), grub = null, geld = null, comum = null
      c.forEach(v => { let n = String(v.getName()); if (n == 'Grub') grub = v; else if (n == 'Geld') geld = v; else if (v.soberania$getVassalId() === null) comum = v })
      if (!comum && t - a_t0 == 100) { let it = colony.getServerBuildingManager().getBuildings().values().iterator(); while (it.hasNext()) { let b = it.next(); if (b.hasModule(A_Tav)) b.getModule(A_Tav).spawnVisitor() } }
      if (!grub || !geld || !comum) return
      if (![grub, geld, comum].every(v => v.getEntity().isPresent())) return
      a_atores = [[grub, -12.5], [geld, -10.5], [comum, -8.5]]
      console.info(`[altura] atores: ${a_atores.map(a => a[0].getName() + ' h=' + a[0].getHeightModifier()).join(', ')}`)
      a_fase = 1; a_marca = t
      a_atores.forEach(a => { a[0].setHeightModifier(0.85); a[0].markDirty(0) })
    }
    if (a_fase == 1 || a_fase == 3) a_atores.forEach(a => a[0].getEntity().ifPresent(e => server.runCommandSilent(`tp ${e.getStringUuid ? e.getStringUuid() : e.uuid} ${a[1]} -60 4.5 180 0`)))
    if ((a_fase == 1 || a_fase == 3) && t - a_marca == 200) server.runCommandSilent('tick freeze')
    if ((a_fase == 1 || a_fase == 3) && t - a_marca == 215) global.altura.foto = a_fase == 1 ? 'altura_085' : 'altura_115'
    if ((a_fase == 1 || a_fase == 3) && t - a_marca == 235) {
      if (a_fase == 3) { global.altura.fim = true; console.info('[altura] fim'); return }
      server.runCommandSilent('tick unfreeze'); a_fase = 3; a_marca = t
      a_atores.forEach(a => { a[0].setHeightModifier(1.15); a[0].markDirty(0) })
    }
  } catch (e) { console.error('[altura] ' + e); global.altura.fim = true }
})
