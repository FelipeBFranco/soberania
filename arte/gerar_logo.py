"""Gera o logo do Soberania em blocos 3D (e o ícone) a partir de letras em pixel. Uso: python gerar_logo.py"""
import random
from PIL import Image, ImageDraw, ImageFilter

FONTE = {
 'S': ".#####|######|##....|#####.|.#####|....##|######|#####.", 'O': ".####.|######|##..##|##..##|##..##|##..##|######|.####.",
 'B': "#####.|######|##..##|#####.|######|##..##|######|#####.", 'E': "######|######|##....|#####.|#####.|##....|######|######",
 'R': "#####.|######|##..##|######|#####.|##.##.|##..##|##..##", 'A': ".####.|######|##..##|##..##|######|######|##..##|##..##",
 'N': "##..##|###.##|######|######|##.###|##..##|##..##|##..##", 'I': "####|####|.##.|.##.|.##.|.##.|####|####"}
MINI = {'F': "####|#...|###.|#...|#...", 'E': "####|#...|###.|#...|####", 'R': "###.|#..#|###.|#.#.|#..#", 'O': ".##.|#..#|#..#|#..#|.##.",
 'M': "#...#|##.##|#.#.#|#...#|#...#", 'A': ".##.|#..#|####|#..#|#..#", 'N': "#..#|##.#|#.##|#..#|#..#", ' ': "..|..|..|..|.."}
COROA = "#..#..#|#..#..#|##.#.##|#######|#######"
FERRO = [(236,240,246),(222,227,235),(206,212,222),(190,197,208),(174,181,194),(157,165,179),(140,148,163),(124,132,148)]
OURO = [(255,226,128),(250,208,96),(240,186,72),(226,164,54),(206,142,42)]
ROXO = [(214,170,255),(190,136,248),(168,108,236),(146,84,220),(124,64,198)]
LARANJA = [(255,205,150),(246,178,112),(232,152,84),(214,130,66),(190,110,54)]

def celulas(texto, fonte, esp=1):
    x, r = 0, []
    for ch in texto:
        linhas = fonte[ch].split('|')
        r += [(x + i, j, n) for n, _ in [(ch, 0)] for j, l in enumerate(linhas) for i, c in enumerate(l) if c == '#']
        x += len(linhas[0]) + esp
    return r, x - esp

class Cena:
    """Projeção em perspectiva com a câmera um pouco abaixo do centro, como no logo do jogo."""
    def __init__(s, w, h, escala, cx, cy, dist=95, olho=(0, 9)):
        s.im = Image.new('RGBA', (w, h)); s.d = ImageDraw.Draw(s.im); s.e, s.cx, s.cy, s.dist, s.olho = escala, cx, cy, dist, olho
    def p(s, x, y, z):
        k = s.dist / (s.dist + z); ox, oy = s.olho
        return (s.cx + ((x - ox) * k + ox) * s.e, s.cy + ((y - oy) * k + oy) * s.e)
    def quad(s, pts, cor): s.d.polygon([s.p(*a) for a in pts], fill=cor + (255,))
    def bloco(s, cel, x0, y0, t, cor, prof, lado, sub=4, semente=1):
        rnd = random.Random(semente); occ = {(a, b) for a, b, *_ in cel}
        P = lambda i, j, z: (x0 + i * t, y0 + j * t, z)
        esc = lambda c, f: tuple(max(0, min(255, int(v * f))) for v in c)
        for camada in range(prof, 0, -1):
            z1, z0 = camada * t, (camada - 1) * t
            for i, j in sorted(occ, key=lambda c: abs(c[0] * t + x0), reverse=True):
                f = .55 + .45 * (1 - camada / prof)
                n = rnd.uniform(.9, 1.1)
                if (i, j + 1) not in occ: s.quad([P(i, j + 1, z0), P(i + 1, j + 1, z0), P(i + 1, j + 1, z1), P(i, j + 1, z1)], esc(lado, .62 * f * n))
                if (i, j - 1) not in occ: s.quad([P(i, j, z0), P(i + 1, j, z0), P(i + 1, j, z1), P(i, j, z1)], esc(lado, 1.25 * f * n))
                if (i + 1, j) not in occ: s.quad([P(i + 1, j, z0), P(i + 1, j + 1, z0), P(i + 1, j + 1, z1), P(i + 1, j, z1)], esc(lado, .85 * f * n))
                if (i - 1, j) not in occ: s.quad([P(i, j, z0), P(i, j + 1, z0), P(i, j + 1, z1), P(i, j, z1)], esc(lado, .85 * f * n))
        for i, j in occ:
            base = cor[min(j, len(cor) - 1)]
            for a in range(sub):
                for b in range(sub):
                    n = rnd.uniform(.93, 1.05); u, v, q = i + a / sub, j + b / sub, 1 / sub
                    if b == 0 and (i, j - 1) not in occ: n *= 1.13
                    if a == 0 and (i - 1, j) not in occ: n *= 1.07
                    if b == sub - 1 and (i, j + 1) not in occ: n *= .76
                    if a == sub - 1 and (i + 1, j) not in occ: n *= .84
                    s.quad([P(u, v, 0), P(u + q, v, 0), P(u + q, v + q, 0), P(u, v + q, 0)], esc(base, n))

def contorno(im, px, cor=(24, 18, 34), sombra=True):
    a = im.getchannel('A'); g = a
    for _ in range(px // 2): g = g.filter(ImageFilter.MaxFilter(5))
    r = Image.new('RGBA', im.size)
    if sombra:
        s = Image.new('RGBA', im.size, (12, 6, 24, 0)); s.putalpha(g.filter(ImageFilter.GaussianBlur(px * 1.6)).point(lambda v: int(v * .75))); r.alpha_composite(s, (0, px))
    c = Image.new('RGBA', im.size, cor + (0,)); c.putalpha(g); r.alpha_composite(c); r.alpha_composite(im); return r

def logo():
    e = 40; w, h = 2800, 1000
    c = Cena(w, h, e, w / 2, 230); tit, larg = celulas('SOBERANIA', FONTE); x0 = -larg / 2
    cor, _ = celulas(' ', {' ': '.'}); co = [(i, j) for j, l in enumerate(COROA.split('|')) for i, ch in enumerate(l) if ch == '#']
    c.bloco(tit, x0, 0, 1, FERRO, 5, (92, 84, 118), semente=5)
    c.bloco(co, x0 + 7 + 3 - 3.5 * .8, -5 * .8 - .25, .8, OURO, 3, (150, 96, 30), semente=8)     # coroa sobre o O
    t, y = .62, 10.1; partes = [('FERRO', LARANJA, (112, 60, 28)), ('E', FERRO, (70, 70, 86)), ('MANA', ROXO, (66, 34, 112))]
    ls = [celulas(p, MINI)[1] * t for p, _, _ in partes]; x = -(sum(ls) + 2 * 2.2) / 2
    for (p, co_, la), l in zip(partes, ls):
        c.bloco(celulas(p, MINI)[0], x, y, t, co_, 3, la, sub=2, semente=len(p)); x += l + 2.2
    im = contorno(c.im, 12); return im.crop(im.getbbox())

def icone(fundo):
    f = Image.open(fundo).convert('RGB'); W, H = f.size; l = 760; cx = int(W * .47)
    f = f.crop((cx - l // 2, 150, cx + l // 2, 150 + l)).resize((1024, 1024), Image.LANCZOS).filter(ImageFilter.GaussianBlur(7)).point(lambda v: int(v * .72)).convert('RGBA')
    c = Cena(1024, 1024, 53, 512, 345, dist=60, olho=(0, 5)); s, _ = celulas('S', FONTE)
    c.bloco(s, -3.6, 0, 1.2, FERRO, 4, (92, 84, 118), semente=5)
    co = [(i, j) for j, l_ in enumerate(COROA.split('|')) for i, ch in enumerate(l_) if ch == '#']; c.bloco(co, -3.15, -4.75, .9, OURO, 3, (150, 96, 30), semente=8)
    f.alpha_composite(contorno(c.im, 16))
    b = Image.new('RGBA', f.size); d = ImageDraw.Draw(b); d.rectangle((0, 0, 1023, 1023), outline=(217, 164, 65, 255), width=26); d.rectangle((26, 26, 997, 997), outline=(40, 26, 58, 255), width=12); f.alpha_composite(b)
    return f.resize((512, 512), Image.LANCZOS)

if __name__ == '__main__':
    lg = logo(); lg.save('logo.png'); print('logo', lg.size)
    icone('capa-dia.png').save('icone.png')
    b = Image.open('capa-dia.png').convert('RGBA'); w = 1050; l = lg.resize((w, lg.height * w // lg.width), Image.LANCZOS); b.alpha_composite(l, ((1920 - w) // 2, 60)); b.convert('RGB').save('banner.jpg', quality=90)
