"""Gera os layouts do FancyMenu/Drippy e as imagens usadas por eles. Uso: python gerar_menu.py (depois de gerar_logo.py)"""
import os, uuid
from PIL import Image, ImageDraw
A = os.path.dirname(os.path.abspath(__file__)); F = os.path.join(A, '..', 'config', 'fancymenu'); IMG = os.path.join(F, 'assets'); LAY = os.path.join(F, 'customization')
for d in (IMG, LAY): os.makedirs(d, exist_ok=True)
SRC = '[source:local]/config/fancymenu/assets/'
uid = lambda s: str(uuid.uuid5(uuid.NAMESPACE_DNS, 'soberania.' + s)) + '-1797900000000'

def imagens():
    dia = Image.open(f'{A}/capa-dia.png').convert('RGB'); g = Image.new('L', (1920, 1)); g.putdata([int(150 * max(0, 1 - x / 900) ** 1.3) for x in range(1920)])
    dia.paste(Image.new('RGB', dia.size, (18, 10, 28)), (0, 0), g.resize(dia.size)); dia.save(f'{IMG}/fundo_menu.png', optimize=True)
    Image.open(f'{A}/capa-noite.png').convert('RGB').save(f'{IMG}/fundo_carregamento.png', optimize=True)
    lg = Image.open(f'{A}/logo.png'); lg.resize((1200, lg.height * 1200 // lg.width), Image.LANCZOS).save(f'{IMG}/logo.png', optimize=True)
    ic = Image.open(f'{A}/icone.png'); [ic.resize((n, n), Image.LANCZOS).save(f'{IMG}/icone{n}.png') for n in (16, 32)]
    for nome, base, luz, borda in (('botao', (38, 34, 50), (62, 56, 80), (96, 88, 122)), ('botao_foco', (72, 48, 108), (108, 74, 158), (240, 186, 72)), ('botao_inativo', (30, 28, 36), (40, 38, 48), (56, 54, 66))):
        im = Image.new('RGBA', (160, 20)); d = ImageDraw.Draw(im)
        d.rectangle((0, 0, 159, 19), fill=(16, 10, 24, 235)); d.rectangle((1, 1, 158, 18), fill=borda + (255,)); d.rectangle((2, 2, 157, 17), fill=base + (235,)); d.line((2, 2, 157, 2), fill=luz + (255,)); d.line((2, 3, 157, 3), fill=luz + (140,))
        for x, y in ((1, 1), (158, 1), (1, 18), (158, 18)): im.putpixel((x, y), (16, 10, 24, 235))
        im.resize((640, 80), Image.NEAREST).save(f'{IMG}/{nome}.png')

def sec(nome, **k): return nome + ' {\n' + ''.join(f'  {a} = {b}\n' for a, b in k.items()) + '}\n\n'
def layout(ident, fundo, corpo):
    c = uid(ident + 'c')
    return 'type = fancymenu_layout\n\n' + sec('layout-meta', identifier=ident, render_custom_elements_behind_vanilla='false', last_edited_time=1797900000000, is_enabled='true', randommode='false', randomgroup=1, randomonlyfirsttime='false', layout_index=0, **{f'[loading_requirement_container_meta:{c}]': '[groups:][instances:]'}) \
        + sec('customization', action='setscale', scale='2.0') + sec('customization', action='autoscale', basewidth=1920, baseheight=1080) \
        + sec('menu_background', image_path=SRC + fundo, slide='false', repeat_texture='false', parallax='false', parallax_intensity='0.02', invert_parallax='false', restart_animated_on_menu_load='false', instance_identifier=uid(ident + 'bg'), background_type='image') \
        + sec('customization', action='backgroundoptions', keepaspectratio='true') \
        + sec('scroll_list_customization', preserve_scroll_list_header_footer_aspect_ratio='true', render_scroll_list_header_shadow='true', render_scroll_list_footer_shadow='true', show_scroll_list_header_footer_preview_in_editor='false', repeat_scroll_list_header_texture='false', repeat_scroll_list_footer_texture='false', show_screen_background_overlay_on_custom_background='false', apply_vanilla_background_blur='false') + 'layout_action_executable_blocks {\n}\n\n' + corpo
def comum(i, anc, x, y, w, h, **k):
    c = uid(i + 'req')
    return dict(instance_identifier=i, appearance_delay='no_delay', appearance_delay_seconds='1.0', fade_in_v2='no_fading', fade_in_speed='1.0', fade_out='no_fading', fade_out_speed='1.0', base_opacity='1.0', auto_sizing='false', auto_sizing_base_screen_width=1920, auto_sizing_base_screen_height=1080, sticky_anchor='false', anchor_point=anc, x=x, y=y, width=w, height=h, stretch_x='false', stretch_y='false', stay_on_screen='false', element_loading_requirement_container_identifier=c, **{f'[loading_requirement_container_meta:{c}]': '[groups:][instances:]'}, enable_parallax='false', parallax_intensity_v2='0.5', invert_parallax='false', animated_offset_x=0, animated_offset_y=0, load_once_per_session='false', in_editor_color='#FFC800FF', layer_hidden_in_editor='false', rotation_degrees='0.0', advanced_rotation_mode='false', vertical_tilt_degrees='0.0', advanced_vertical_tilt_mode='false', horizontal_tilt_degrees='0.0', advanced_horizontal_tilt_mode='false', **k)
def imagem(n, arq, *p, **k): return sec('element', source=SRC + arq, repeat_texture='false', nine_slice_texture='false', image_tint='#FFFFFF', restart_animated_on_menu_load='false', element_type='image', **comum(uid(n), *p, **k))
def botao(i, *p, oculto=False, pele=True, **k):
    e, w = uid(i + 'exe'), uid(i + 'act')
    s = dict(backgroundnormal=SRC + 'botao.png', backgroundhovered=SRC + 'botao_foco.png', background_texture_inactive=SRC + 'botao_inativo.png') if pele and not oculto else {}
    return sec('vanilla_button', button_element_executable_block_identifier=e, **{f'[executable_block:{e}][type:generic]': '[executables:]'}, **s, restartbackgroundanimations='true', nine_slice_custom_background='false', navigatable='true', widget_active_state_requirement_container_identifier=w, **{f'[loading_requirement_container_meta:{w}]': '[groups:][instances:]'}, nine_slice_border_x=5, nine_slice_border_y=5, is_template='false', **{f'template_apply_{x}': 'false' for x in ('width', 'height', 'posx', 'posy', 'opacity', 'visibility', 'label')}, template_share_with='buttons', nine_slice_slider_handle='false', nine_slice_slider_handle_border_x=5, nine_slice_slider_handle_border_y=5, element_type='vanilla_button', **comum(i, *(p or ('vanilla', 0, 0, 200, 20))), is_hidden=str(oculto).lower(), automated_button_clicks=0, **k)

def titulo():      # medidas para uma tela de 960x540 (escala 2 em 1080p)
    X, W, y = 44, 200, 190; b = imagem('logo', 'logo.png', 'top-left', 30, 34, 330, 107)
    for i, d in (('mc_titlescreen_singleplayer_button', 0), ('mc_titlescreen_multiplayer_button', 27), ('forge_titlescreen_mods_button', 54), ('mc_titlescreen_options_button', 81), ('mc_titlescreen_quit_button', 118)): b += botao(i, 'top-left', X, y + d, W, 20)
    for i, d in (('mc_titlescreen_language_button', 0), ('mc_titlescreen_accessibility_button', 24), ('376388', 0), ('604388', 24)): b += botao(i, 'top-left', X + d, y + 150, 20, 20, pele=False)
    b += botao('minecraft_splash_widget', 'top-left', 290, 118, 100, 20, pele=False)
    for i in ('minecraft_logo_widget', 'mc_titlescreen_realms_button', 'minecraft_realms_notification_icons_widget'): b += botao(i, oculto=True)
    return layout('title_screen', 'fundo_menu.png', b)
def carregamento():
    b = imagem('logo_c', 'logo.png', 'mid-centered', -200, -150, 400, 129)
    b += sec('element', bar_color='#F0BA48FF', background_color='#1A1026C8', direction='right', progress_for_element_anchor='false', progress_source=1, source=1, value_mode='float', smooth_filling_animation='true', element_type='progress_bar', **comum(uid('barra'), 'bottom-centered', -190, -56, 380, 8))
    for i in ('mojang_logo', 'progress_bar'): b += botao(i, oculto=True)
    return layout('drippy_loading_overlay', 'fundo_carregamento.png', b)

if __name__ == '__main__':
    imagens(); w = lambda p, t: open(p, 'w', encoding='utf-8', newline='\n').write(t)
    w(f'{LAY}/soberania_menu.txt', titulo()); w(f'{LAY}/soberania_carregamento.txt', carregamento())
    w(f'{F}/customizablemenus.txt', 'type = customizablemenus\n\n' + ''.join(f'{c} {{\n}}\n\n' for c in ('net.minecraft.client.gui.screens.TitleScreen', 'de.keksuccino.drippyloadingscreen.customization.DrippyOverlayScreen')))
    w(f'{F}/options.txt', "##[general]\n\nB:play_vanilla_menu_music = 'true';\n\n\n##[customization]\n\nB:modpack_mode = 'true';\nB:show_customization_overlay = 'false';\nB:advanced_customization_mode = 'false';\n\n\n##[window]\n\nB:show_custom_window_icon = 'true';\nS:custom_window_icon_16 = '/config/fancymenu/assets/icone16.png';\nS:custom_window_icon_32 = '/config/fancymenu/assets/icone32.png';\nS:custom_window_title = 'Soberania: Ferro e Mana';\n\n\n##[tutorial]\n\nB:show_welcome_screen = 'false';\n")
