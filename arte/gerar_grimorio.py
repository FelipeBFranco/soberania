"""Desenha o Grimório do Destino (16x16), item da ponte que sorteia uma habilidade única.

    <python com PIL> -I arte/gerar_grimorio.py
"""
import os
from PIL import Image
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
COR = {'.': (0, 0, 0, 0), 'k': (24, 12, 40, 255), 'r': (62, 28, 104, 255), 'R': (92, 44, 150, 255), 'h': (134, 78, 200, 255),
       'g': (214, 160, 52, 255), 'G': (255, 216, 110, 255), 'p': (232, 222, 196, 255), 'P': (188, 172, 140, 255), 'c': (110, 240, 255, 255), 'w': (235, 255, 255, 255)}
DESENHO = """
................
..kkkkkkkkkkk...
.kGgrrrrrrrgGk..
.kgRhhhhhhhRgk..
.krhRRRgRRRhrkk.
.krhRRgcgRRhrPk.
.krhRgcwcgRhrpk.
.krhgcwwwcghrPk.
.krhRgcwcgRhrpk.
.krhRRgcgRRhrPk.
.krhRRRgRRRhrpk.
.kgRhhhhhhhRgPk.
.kGgrrrrrrrgGpk.
.kkPpPpPpPpPpPk.
..kkkkkkkkkkkkk.
................
""".strip().split('\n')
im = Image.new('RGBA', (16, 16))
for y, linha in enumerate(DESENHO):
    for x, c in enumerate(linha): im.putpixel((x, y), COR[c])
im.save(os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania/textures/item/grimorio_do_destino.png'))
