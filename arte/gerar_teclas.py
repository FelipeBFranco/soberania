"""Teclas padrão do pack (Default Options). Uso: python gerar_teclas.py [options.txt do jogador para atualizar]"""
import os, re, sys
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'config', 'defaultoptions'); os.makedirs(R, exist_ok=True)
# ação: (tecla nova, modificador, tecla original). O Tensura fica com Z X C V R B N e Alt; nada usa Ctrl nas teclas de combate (Ctrl é correr).
T = {
 'key.ftbquests.quests': ('l', '', 'unknown'), 'key.advancements': ('l', 'CONTROL', 'l'),
 'key.irons_spellbooks.spellbook_cast': ('g', '', 'v'), 'key.irons_spellbooks.spell_wheel': ('h', '', 'r'), 'key.irons_spellbooks.spell_bar_modifier': ('unknown', '', 'left.alt'),
 'key.sophisticatedbackpacks.open_backpack': ('k', '', 'b'), 'key.sophisticatedbackpacks.inventory_interaction': ('k', 'SHIFT', 'c'),
 'key.sophisticatedbackpacks.toggle_upgrade_1': ('unknown', '', 'z:ALT'), 'key.sophisticatedbackpacks.toggle_upgrade_2': ('unknown', '', 'x:ALT'),
 'key.toms_storage.open_terminal': ('b', 'CONTROL', 'b'), 'key.tensuraplunder.mimicry_ability': ('b', 'SHIFT', 'r'),
 'key.greatsage.menu': ('y', '', 'g'), 'key.greatsage.scan': ('y', 'CONTROL', 'b'), 'key.greatsage.assess': ('y', 'SHIFT', 'v'), 'key.greatsage.magic_sense': ('u', '', 'n'), 'key.greatsage.thought_acceleration': ('u', 'CONTROL', 'h'),
 'gui.xaero_new_waypoint': ('j', '', 'b'), 'gui.xaero_waypoints_key': ('j', 'CONTROL', 'u'), 'gui.xaero_minimap_settings': ('unknown', '', 'y'), 'gui.xaero_enlarge_map': ('unknown', '', 'z'), 'gui.xaero_open_settings': ('unknown', '', 'right.bracket'), 'key.ftbchunks.map': ('m', 'CONTROL', 'm'),
 'key.ars_nouveau.open_book': ('o', '', 'c'), 'key.ars_nouveau.selection_hud': ('o', 'CONTROL', 'v'), 'key.ars_nouveau.previous_slot': ('comma', '', 'z'), 'key.ars_nouveau.next_slot': ('period', '', 'x'), 'key.ars_nouveau.head_curio_hotkey': ('unknown', '', 'g'),
 'key.occultism.backpack': ('k', 'CONTROL', 'b'), 'key.occultism.ender_bag': ('u', 'SHIFT', 'v'), 'key.occultism.storage_remote': ('n', 'SHIFT', 'n'),
 'key.mekanism.mode': ('i', '', 'n'), 'key.mekanism.description': ('i', 'SHIFT', 'n:SHIFT'), 'key.modularrouters.moduleInfo': ('i', 'CONTROL', 'i'), 'key.modularrouters.configure': ('semicolon', '', 'c'),
 'key.mekanism.head_mode': ('keypad.7', '', 'v'), 'key.mekanism.chest_mode': ('keypad.8', '', 'g'), 'key.mekanism.legs_mode': ('keypad.9', '', 'j'), 'key.mekanism.feet_mode': ('keypad.6', '', 'b'), 'key.mekanism.key_hud': ('keypad.4', '', 'h'),
 'key.cataclysm.ability': ('f6', '', 'v'), 'key.cataclysm.helmet_ability': ('f7', '', 'c'), 'key.cataclysm.chestplate_ability': ('f8', '', 'y'), 'key.cataclysm.boots_ability': ('f9', '', 'v'),
 'key.twilightforest.zoom': ('keypad.3', '', 'z'), 'key.twilightforest.item_display_map_cycle': ('keypad.multiply', '', 'c'), 'key.twilightforest.swap_hotbar': ('keypad.divide', '', 'v'),
 'key.hexerei.glasses_zoom': ('keypad.decimal', '', 'z'), 'key.hexerei.broomActivate': ('h', 'CONTROL', 'g'), 'key.curios.open.desc': ('e', 'CONTROL', 'g'), 'supplementaries.keybind.quiver': ('n', 'CONTROL', 'v'),
 'chloride.zoom': ('p', '', 'c'), 'key.socialInteractions': ('unknown', '', 'p'), 'iris.keybind.reload': ('unknown', '', 'r'), 'iris.keybind.toggleShaders': ('unknown', '', 'k'), 'iris.keybind.shaderPackSelection': ('unknown', '', 'o'), 'key.kubejs.kubedex': ('unknown', '', 'k'),
}
cod = lambda t: 'key.keyboard.' + t
with open(f'{R}/keybindings.txt', 'w', encoding='utf-8', newline='\n') as f:
    for k, (t, m, _) in T.items(): f.write(f'key_{k}:{cod(t)}:{m}\n')
with open(f'{R}/options.txt', 'w', encoding='utf-8', newline='\n') as f: f.write('lang:pt_br\ndarkMojangStudiosBackground:true\n')
if len(sys.argv) > 1:      # só troca o que o jogador nunca mudou
    p = sys.argv[1]; t = open(p, encoding='utf-8').read(); n = 0; fora = []
    for k, (nova, m, velha) in T.items():
        alvo = f'key_{k}:{cod(nova)}' + (f':{m}' if m else ''); a = re.search(rf'^key_{re.escape(k)}:(.*)$', t, re.M)
        if not a: t += alvo + '\n'; n += 1
        elif a[1].rstrip(':') == cod(velha): t = t.replace(a[0], alvo); n += 1
        elif a[0] != alvo: fora.append(a[0])
    open(p, 'w', encoding='utf-8', newline='\n').write(t); print('trocadas', n, 'mantidas do jogador', fora)
