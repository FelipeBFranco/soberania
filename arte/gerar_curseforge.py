"""Ícones 400×400 (exigência do CurseForge) do pack e do Soberania Bridge. Uso: python gerar_curseforge.py"""
from PIL import Image, ImageDraw, ImageFilter
from gerar_logo import Cena, contorno, COROA, FERRO, OURO, ROXO, LARANJA
PONTE = ".....#####.....|..###########..|###############|###############|#####.....#####|####.......####|###.........###|###.........###"
tons = lambda c, n: [tuple(int(c[int(k)][q] + (c[min(int(k) + 1, len(c) - 1)][q] - c[int(k)][q]) * (k % 1)) for q in range(3)) for k in (i * (len(c) - 1) / (n - 1) for i in range(n))]
cel = lambda s: [(i, j) for j, l in enumerate(s.split('|')) for i, c in enumerate(l) if c == '#']

def bridge(fundo='capa-noite.png'):
    f = Image.open(fundo).convert('RGB'); f = f.crop((520, 150, 1280, 910)).resize((1024, 1024), Image.LANCZOS).filter(ImageFilter.GaussianBlur(9)).point(lambda v: int(v * .8)).convert('RGBA')
    c = Cena(1024, 1024, 56, 512, 480, dist=60, olho=(0, 3)); p = cel(PONTE); x0 = -7.5
    c.bloco([a for a in p if a[0] < 7], x0, 0, 1, tons(LARANJA, 8), 3, (112, 60, 28), semente=3)
    c.bloco([a for a in p if a[0] > 7], x0, 0, 1, tons(ROXO, 8), 3, (66, 34, 112), semente=4)
    c.bloco([a for a in p if a[0] == 7], x0, 0, 1, FERRO, 3, (92, 84, 118), semente=5)
    c.bloco(cel(COROA), -3.5 * .95, -5.6, .95, OURO, 3, (150, 96, 30), semente=8)
    f.alpha_composite(contorno(c.im, 16)); d = ImageDraw.Draw(f)
    d.rectangle((0, 0, 1023, 1023), outline=(146, 84, 220, 255), width=26); d.rectangle((26, 26, 997, 997), outline=(40, 26, 58, 255), width=12)
    return f.resize((400, 400), Image.LANCZOS)

if __name__ == '__main__':
    bridge().save('icone-bridge-400.png'); Image.open('icone.png').convert('RGB').resize((400, 400), Image.LANCZOS).save('icone-400.png')
