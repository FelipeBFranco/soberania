// Uso: copiar para kubejs/server_scripts/zz_livro.js SÓ no servidor de teste. Confere o Livro da Soberania e a Ampulheta: o livro carregou
// inteiro, todo item citado existe, todo link aponta para uma entrada que existe e as peças Java do renascimento continuam lá.
ServerEvents.loaded(event => {
  let server = event.server, ok = 0, ruim = 0
  let diz = (certo, txt) => { if (certo) { ok++; console.info('[livro] OK ' + txt) } else { ruim++; console.error('[livro] FALHA ' + txt) } }
  let livro = Java.loadClass('com.klikli_dev.modonomicon.data.BookDataManager').get().getBook('soberania:livro')
  diz(!!livro, 'livro carregado')
  if (livro) {
    let ents = [], pags = 0, itens = {}, links = []
    livro.getCategories().values().iterator().forEachRemaining(c => c.getEntries().values().iterator().forEachRemaining(e => ents.push(e)))
    ents.forEach(e => { pags += e.getPages().size() })
    diz(livro.getCategories().size() == 8, `capítulos: ${livro.getCategories().size()}`)
    diz(ents.length == 74, `entradas: ${ents.length}`); diz(pags == 200, `páginas: ${pags}`)
    let idioma = JsonIO.read('config/openloader/packs/soberania-pt-br/assets/soberania/lang/pt_br.json')
    ents.forEach(e => diz(!!idioma.get(String(e.getName())), `nome traduzido: ${e.getName()}`))
    idioma.forEach((k, v) => {
      if (!String(k).startsWith('livro.soberania.')) return
      ;(String(v).match(/item:\/\/[a-z_0-9:\/]+/g) || []).forEach(i => itens[i.substring(7)] = 1)
      ;(String(v).match(/entry:\/\/[a-z_0-9:\/]+/g) || []).forEach(i => links.push(i.substring(8).replace('soberania:livro/', '')))
    })
    let nomes = ents.map(e => String(e.getId()).replace('soberania:', ''))
    links.forEach(l => diz(nomes.indexOf(l) >= 0, `link: ${l}`)); Object.keys(itens).forEach(i => diz(Item.exists(i), `item citado: ${i}`))
  }
  ;['soberania:livro_da_soberania', 'soberania:ampulheta_do_renascimento'].forEach(i => diz(Item.exists(i), `item: ${i}`))
  diz(Item.of('soberania:ampulheta_do_renascimento').maxDamage == 2, 'ampulheta com 2 usos')
  let receitas = {}; server.recipeManager.getRecipes().iterator().forEachRemaining(h => { receitas[String(h.id())] = 1 })
  diz(receitas['soberania:livro_da_soberania'], 'receita do livro'); diz(receitas['soberania:ponte/selo_de_vassalagem'], 'receita citada no livro')
  try { diz(!!Java.loadClass('io.github.manasmods.tensura.item.misc.ResetScrollItem').resetEverything, 'ResetScrollItem.resetEverything') } catch (e) { diz(false, String(e)) }
  // As mesmas duas checagens de lugar seguro que a Ampulheta faz antes de virar.
  let ow = server.overworld()
  try { diz(global.renascerSeguro(ow, ow.getSharedSpawnPos()) === true, 'renascer no mundo normal é permitido') } catch (e) { diz(false, String(e)) }
  try { let inferno = server.getLevel('tensura:hell'); if (inferno) diz(global.renascerSeguro(inferno, ow.getSharedSpawnPos()) === false, 'renascer no Inferno é recusado') } catch (e) { diz(false, 'inferno: ' + e) }
  console.info(`[livro] FIM ok=${ok} falhas=${ruim}`)
})
