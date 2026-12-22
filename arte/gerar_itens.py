"""Texturas 16×16 dos componentes das travas v2 (o Coração é animado). Uso: python gerar_itens.py"""
import json, math, os
from PIL import Image
D = '../kubejs/assets/soberania/textures/item/'; os.makedirs(D, exist_ok=True)
PAL = {'k': (28, 20, 38), 'f': (124, 132, 148), 'F': (174, 181, 194), 'W': (236, 240, 246), 'c': (150, 82, 38), 'C': (214, 130, 66), 'L': (255, 205, 150), 'o': (166, 104, 30), 'O': (226, 164, 54), 'Y': (255, 226, 128),
       'p': (196, 170, 126), 'P': (232, 212, 168), 'H': (250, 238, 206), 'q': (92, 44, 160), 'R': (146, 84, 220), 'r': (214, 170, 255)}
PECA = ["......kkkk......", "..kk.kWWFFk.kk..", ".kWFkkWFFfkkFfk.", ".kFFFWFFFFFFFfk.", "..kFWFkkkkFFfk..", ".kkWFkCLLCkFfkk.", "kWWFkCLYYLCkFFfk", "kWFFkLYkkYLkFFfk",
        "kFFFkLYkkYLkFFfk", "kFFfkCLYYLCkFffk", ".kkFFkCLLCkFfkk.", "..kFFFkkkkFffk..", ".kFFFFFFFFFfffk.", ".kFfkkFFffkkffk.", "..kk.kFfffk.kk..", "......kkkk......"]
SIGILO = ["................", "..kkkkkkkkkkkk..", ".kHHPPPPPPPPppk.", ".kpHHPPPPPPPPpk.", "..kHPPPrRPPPpk..", "..kHPPrRRqPPpk..", "..kHPrRPPRqPpk..", "..kHPRPrRPqPpk..",
          "..kHPRPRqPqPpk..", "..kHPRqPPqqPpk..", "..kHPPRqqqPPpk..", "..kHPPPqqPPPpk..", ".kpPPPPPPPPPPpk.", ".kPPPPPPPPPpppk.", "..kkkkkkkkkkkk..", "................"]
CORACAO = [".....k.kk.k.....", "....kYkYYkOk....", "....kYOYOOOk....", "..kkkOOOOOokkk..", ".kRRRkkkkkkRRqk.", "kRrrRRRkkRRrRRqk", "kRrWrRRRRRRRRRqk", "kRrrRRRRRRRRRqqk",
           "kRRRRRRRRRRRRqqk", ".kRRRRRRRRRRqqk.", "..kRRRRRRRRqqk..", "...kRRRRRRqqk...", "....kRRRRqqk....", ".....kRRqqk.....", "......kqqk......", ".......kk......."]
def pinta(l, f=lambda c, x, y: c):
    im = Image.new('RGBA', (16, 16)); assert len(l) == 16 and all(len(a) == 16 for a in l), [len(a) for a in l]
    [im.putpixel((x, y), f(PAL[c], x, y) + (255,)) for y, a in enumerate(l) for x, c in enumerate(a) if c != '.']; return im
def brilho(k, n):
    def f(c, x, y):
        if y < 4 or sum(c) < 110: return c
        faixa = max(0, 1 - abs((x + y) - (k / n * 44 - 6)) / 2.5); pulso = .10 * math.sin(2 * math.pi * k / n)
        return tuple(min(255, int(v * (1 + pulso) + (255 - v) * .65 * faixa)) for v in c)
    return f
pinta(PECA).save(D + 'peca_de_mestre.png'); pinta(SIGILO).save(D + 'sigilo_arcano.png')
n = 16; s = Image.new('RGBA', (16, 16 * n)); [s.paste(pinta(CORACAO, brilho(k, n)), (0, 16 * k)) for k in range(n)]; s.save(D + 'coracao_do_reino.png')
json.dump({'animation': {'frametime': 3, 'interpolate': True}}, open(D + 'coracao_do_reino.png.mcmeta', 'w'))
