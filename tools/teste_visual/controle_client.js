const C_Shot = Java.loadClass('net.minecraft.client.Screenshot')
let k_livre = false, k_hud = false, k_id = -1, k_fila = [], k_t = 0
ClientEvents.tick(event => {
  let mc = Client
  if (mc.player && !mc.player.isAlive()) mc.player.respawn()
  if (mc.level && !k_livre) { if (mc.screen) mc.setScreen(null); mc.options.hideGui = !k_hud }
  k_t++
  if (k_fila.length > 0) {
    let f = k_fila[0]
    if (!f.ini) { f.ini = k_t; if (f.fov) mc.options.fov().set(f.fov); if (f.yaw !== null) { mc.player.setYRot(f.yaw); mc.player.setXRot(f.pitch); mc.player.yRotO = f.yaw; mc.player.xRotO = f.pitch; mc.player.setYHeadRot(f.yaw) } }
    if (k_t - f.ini >= f.espera) { C_Shot.grab(mc.gameDirectory, f.nome + '.png', mc.getMainRenderTarget(), m => console.info('[ctl] print ' + f.nome)); k_fila.shift() }
  }
  if (k_t % 5 != 0) return
  let j; try { j = JsonIO.read('kubejs/controle.json') } catch (e) { return }
  if (!j || Number(j.get('id')) == k_id) return
  k_id = Number(j.get('id'))
  if (j.get('sair')) { mc.stop(); return }
  if (j.get('hud') !== null && j.get('hud') !== undefined) k_hud = !!j.get('hud')
  if (j.get('livre') !== null && j.get('livre') !== undefined) k_livre = !!j.get('livre')
  if (j.get('cjs')) try { console.info(`[ctl] cjs → ${eval(String(j.get('cjs')))}`) } catch (e) { console.error(`[ctl] cjs ${e}`) }
  ;(j.get('fotos') || []).forEach(f => k_fila.push({ nome: String(f.get('nome')), espera: Number(f.get('espera') || 40), fov: f.get('fov') ? java_int(f.get('fov')) : null, yaw: f.get('yaw') === null || f.get('yaw') === undefined ? null : Number(f.get('yaw')), pitch: Number(f.get('pitch') || 0), ini: 0 }))
})
function java_int(x) { return Java.loadClass('java.lang.Integer').valueOf(String(Math.round(Number(x)))) }
