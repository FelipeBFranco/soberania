let c_id = -1
ServerEvents.tick(event => {
  let server = event.server; if (server.getTickCount() % 5 != 0 || server.players.size() == 0) return
  let j; try { j = JsonIO.read('kubejs/controle.json') } catch (e) { return }
  if (!j || Number(j.get('id')) == c_id) return
  c_id = Number(j.get('id'))
  let l = j.get('server') || []
  l.forEach(s => { try { let r = server.runCommand(String(s)); console.info(`[ctl] ${c_id} ${s} → ${r}`) } catch (e) { console.error(`[ctl] ${s}: ${e}`) } })
  if (j.get('js')) try { console.info(`[ctl] js → ${eval(String(j.get('js')))}`) } catch (e) { console.error(`[ctl] js ${e}`) }
})
