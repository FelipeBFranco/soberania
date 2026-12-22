const A_Shot = Java.loadClass('net.minecraft.client.Screenshot')
let a_espera = 0
ClientEvents.tick(event => {
  let mc = Client
  if (mc.level) { if (mc.screen) mc.setScreen(null); mc.options.hideGui = true }
  if (global.altura.foto) { let n = global.altura.foto; global.altura.foto = null; A_Shot.grab(mc.gameDirectory, n + '.png', mc.getMainRenderTarget(), m => console.info('[altura] print ' + n)) }
  if (global.altura.fim && ++a_espera == 40) mc.stop()
})
