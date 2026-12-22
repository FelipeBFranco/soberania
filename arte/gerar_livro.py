"""Texturas do Livro da Soberania e da Ampulheta do Renascimento. Uso: python gerar_livro.py [modonomicon.jar]
As telas partem das do Modonomicon (CC-BY-4.0, klikli-dev, Patchouli e Arcana) recoloridas; capa, itens e fundos são do pack."""
import glob, io, json, math, os, random, sys, zipfile
from PIL import Image, ImageDraw, ImageEnhance, ImageFilter
AQUI = os.path.dirname(os.path.abspath(__file__)); A = AQUI + '/../kubejs/assets/soberania/textures/'
ITEM, GUI = A + 'item/', A + 'gui/livro/'; os.makedirs(ITEM, exist_ok=True); os.makedirs(GUI, exist_ok=True)
jar = sys.argv[1] if len(sys.argv) > 1 else sorted(glob.glob(AQUI + '/../bridge/run/mods/modonomicon*.jar'))[-1]
Z = zipfile.ZipFile(jar); base = lambda n: Image.open(io.BytesIO(Z.read(f'assets/modonomicon/textures/gui/{n}.png'))).convert('RGBA')
OURO = [(92, 54, 16), (166, 104, 30), (226, 164, 54), (255, 226, 128)]; COURO = [(20, 12, 32), (38, 22, 62), (58, 34, 94), (82, 50, 130)]
mist = lambda a, b, t: tuple(int(x + (y - x) * t) for x, y in zip(a, b))
def rampa(cores, t): t = max(0, min(.999, t)) * (len(cores) - 1); return mist(cores[int(t)], cores[int(t) + 1], t - int(t))
lum = lambda p: (p[0] * .3 + p[1] * .59 + p[2] * .11) / 255
def troca(im, caixa, f):
    for y in range(caixa[1], caixa[3]):
        for x in range(caixa[0], caixa[2]):
            p = im.getpixel((x, y))
            if p[3]: im.putpixel((x, y), f(p, x, y) + (p[3],))
def canto(im, x, y, sx, sy, n=9):
    """Cantoneira de ouro: triângulo com filete, espelhado nos quatro cantos."""
    for a in range(n):
        for b in range(n - a):
            t = 1 if a == 0 or b == 0 else .72 if a + b < n - 2 else .3
            im.putpixel((x + sx * a, y + sy * b), rampa(OURO, t) + (255,))
    im.putpixel((x + sx * 2, y + sy * 2), (214, 170, 255, 255)); im.putpixel((x + sx * 3, y + sy * 2), (146, 84, 220, 255)); im.putpixel((x + sx * 2, y + sy * 3), (146, 84, 220, 255))
COROA = ["#..#..#", "#..#..#", "##.#.##", "#######", "#######"]
def coroa(im, x, y, alfa=255):
    for j, l in enumerate(COROA):
        for i, c in enumerate(l):
            if c == '#': im.putpixel((x + i, y + j), rampa(OURO, .95 - j * .15) + (alfa,))

# ── página aberta: couro roxo, cantos de ouro, pergaminho mais quente ──
c = base('book_content'); couro = lambda p, x, y: rampa(COURO, .15 + lum(p) * 2.6); rnd = random.Random(7)
def folha(p, x, y):
    if lum(p) < .45: return rampa(COURO, .1 + lum(p) * 2) if not (6 < x < 265 and 6 < y < 172) else rampa(OURO, .25 + lum(p))
    d = min(x - 7, 264 - x, y - 6, 171 - y); q = mist(p[:3], (236, 214, 178), max(0, .45 - d * .025)); return mist(q, (150, 104, 170), max(0, .16 - d * .012))
troca(c, (0, 0, 272, 179), folha)
for x, y, sx, sy in ((1, 1, 1, 1), (270, 1, -1, 1), (1, 178, 1, -1), (270, 178, -1, -1)): canto(c, x, y, sx, sy)
for x in range(12, 260):
    for y in (3, 176): c.putpixel((x, y), rampa(OURO, .45 + .3 * math.sin(x / 5)) + (255,))
for y in range(12, 167):
    for x in (3, 268): c.putpixel((x, y), rampa(OURO, .45 + .3 * math.sin(y / 5)) + (255,))
coroa(c, 132, 1)
troca(c, (0, 250, 112, 256), lambda p, x, y: rampa(OURO, .35 + .4 * math.sin(math.pi * x / 110)))      # filete do título
troca(c, (400, 145, 512, 256), lambda p, x, y: (146, 84, 40))                                            # moldura das imagens
c.save(GUI + 'conteudo.png')

# ── moldura do mapa, nós e marcadores ──
q = base('book_frame'); troca(q, (0, 0, q.width, q.height), couro)
for x, y, sx, sy in ((1, 1, 1, 1), (138, 1, -1, 1), (1, 138, 1, -1), (138, 138, -1, -1)): canto(q, x, y, sx, sy, 11)
q.save(GUI + 'quadro.png')
n = base('entry_textures'); troca(n, (0, 0, 256, 26), lambda p, x, y: rampa(OURO, lum(p) * 1.6)); troca(n, (0, 26, 256, 60), lambda p, x, y: rampa([(20, 12, 32), (92, 60, 140), (190, 150, 240), (236, 220, 255)], lum(p)))
troca(n, (0, 130, 256, 256), lambda p, x, y: (226, 164, 54)); n.save(GUI + 'nos.png')
v = base('book_overview'); troca(v, (0, 120, 256, 190), lambda p, x, y: rampa(COURO + [(150, 108, 214)], lum(p) * .95) if lum(p) > .5 and max(p[:3]) - min(p[:3]) < 70 else p[:3]); v.save(GUI + 'marcadores.png')
crafting = base('crafting_textures'); crafting.save(GUI + 'receitas.png')

# ── fundos dos capítulos: a mesma arte da capa do pack, em pixel, com fagulhas que se movem ao arrastar ──
def fundo(origem, nome, cx, tinta, forca, brilho):
    im = Image.open(f'{AQUI}/{origem}.png').convert('RGB'); h = im.height; x0 = max(0, min(im.width - h, int(cx * im.width - h / 2)))
    im = im.crop((x0, 0, x0 + h, h)).resize((512, 512), Image.LANCZOS); im = ImageEnhance.Brightness(im).enhance(brilho); im = Image.blend(im, Image.new('RGB', im.size, tinta), forca)
    m = Image.radial_gradient('L').resize((512, 512)).point(lambda v: int(min(255, v * .75))); im.paste(Image.new('RGB', im.size, (10, 6, 20)), (0, 0), m)
    im.quantize(56, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert('RGB').save(GUI + nome + '.png', optimize=True)
for nome, orig, cx, tinta, forca, brilho in (('fundo_comeco', 'capa-noite', .44, (58, 34, 94), .22, 1.7), ('fundo_reino', 'capa-dia', .44, (20, 24, 50), .28, 1.0), ('fundo_ferro', 'capa-dia', .3, (70, 34, 14), .4, .85),
                                            ('fundo_mana', 'capa-noite', .62, (90, 30, 150), .38, 1.7), ('fundo_mundo', 'capa-noite', .75, (14, 60, 70), .38, 1.7), ('fundo_coroa', 'capa-noite', .44, (130, 80, 20), .36, 1.8)): fundo(orig, nome, cx, tinta, forca, brilho)
def fagulhas(nome, qtd, cores, semente, tam):
    r = random.Random(semente); im = Image.new('RGBA', (512, 512))
    for _ in range(qtd):
        x, y, c0, t = r.randrange(512), r.randrange(512), r.choice(cores), r.choice(tam)
        for dx in range(-t, t + 1):
            for dy in range(-t, t + 1):
                d = abs(dx) + abs(dy)
                if d <= t: im.putpixel(((x + dx) % 512, (y + dy) % 512), c0 + (int(230 * (1 - d / (t + 1)) ** 1.4),))
    im.save(GUI + nome + '.png', optimize=True)
fagulhas('fagulhas_longe', 110, [(190, 136, 248), (146, 84, 220)], 3, (1, 1, 2)); fagulhas('fagulhas_perto', 46, [(255, 226, 128), (214, 170, 255), (246, 178, 112)], 9, (2, 3))

# ── gravuras (o livro desenha 100×100) ──
def gravura(origem, nome, caixa):
    im = Image.open(f'{AQUI}/{origem}').convert('RGB'); w, h = im.size; x, y, l = caixa; im = im.crop((int(x * w), int(y * h), int(x * w + l * h), int(y * h + l * h))).resize((200, 200), Image.LANCZOS)
    im = ImageEnhance.Contrast(ImageEnhance.Brightness(im).enhance(1.12)).enhance(1.06).convert('RGBA'); d = ImageDraw.Draw(im); d.rectangle((0, 0, 199, 199), outline=(92, 54, 16)); d.rectangle((1, 1, 198, 198), outline=(226, 164, 54)); d.rectangle((2, 2, 197, 197), outline=(92, 54, 16)); im.save(GUI + nome + '.png', optimize=True)
gravura('capa-dia.png', 'gravura_reino', (.2, .1, .85)); gravura('galeria/vassalos.jpg', 'gravura_vassalos', (.34, .12, .85)); gravura('capa-noite.png', 'gravura_noite', (.32, .2, .7))
ic = Image.open(AQUI + '/icone.png').convert('RGBA').resize((200, 200), Image.LANCZOS); ic.save(GUI + 'gravura_emblema.png', optimize=True)

# ── itens (animados) ──
PAL = {'k': (20, 12, 32), 'p': (58, 34, 94), 'P': (92, 56, 150), 'V': (124, 80, 190), 'o': (166, 104, 30), 'O': (226, 164, 54), 'Y': (255, 226, 128), 'w': (196, 170, 126), 'W': (240, 224, 188), 'r': (146, 84, 220), 'R': (214, 170, 255), 'H': (250, 240, 255),
       'g': (120, 150, 176), 'G': (190, 220, 236), 's': (236, 176, 70), 'S': (255, 232, 150), 'x': (70, 78, 98)}
GUIA = ["................", "..kkkkkkkkkkkk..", ".kOYVPPPPPPVYOk.", ".kYOPPPPPPPPOYk.", ".kVPPYPYYPYPPpk.", ".kPPPOYOOYOPPpk.", ".kPPPOOOOOOPPpk.", ".kPPPPkkkkPPPpk.",
        ".kPPPkRHrrkPPpk.", ".kPPPkHRrrkPPpk.", ".kPPPPkrrkPPPpk.", ".kOoPPPkkPPPoOk.", ".kYOoppppppoOYk.", ".kWwWWwWWWwWWwk.", "..kkkkkkkkkkkk..", "................"]
AMP = [["....kkkkkkkk....", "...kYOOOOOOok...", "...kkokkkkokk...", "....kGssssgk....", "....kGssssgk....", ".....kGssgk.....", "......kSsk......", ".......kSk......", "......kGSk......", ".....kG.Sgk.....", "....kG..S.gk....", "....kG.sSs.gk...", "...kkosssssokk..", "...kYOOOOOOook..", "....kkkkkkkkk...", "................"]]
AMP = [l[:16].ljust(16, '.') for l in ["....kkkkkkkk....", "...kYOOOOOOok...", "....kkkkkkkk....", "....kGssssgk....", "....kGssssgk....", "....kGGssggk....", ".....kGssgk.....", "......kSsk......", "......kGsk......", ".....kGSsgk.....", "....kGGSsggk....", "....kGsSssgk....", "....kkkkkkkk....", "...kYOOOOOOok...", "....kkkkkkkk....", "................"]]
AMP1 = [l for l in AMP]; AMP1[3] = "....kGxxxxgk...."; AMP1[4] = "....kGxkxxgk...."; AMP1[5] = "....kGGskggk...."; AMP1[10] = "....kGSSssgk...."; AMP1[11] = "....kssSsssk...."
def pinta(l, f=lambda c, ch, x, y: c):
    im = Image.new('RGBA', (16, 16)); assert len(l) == 16 and all(len(a) == 16 for a in l), [len(a) for a in l]
    for y, a in enumerate(l):
        for x, ch in enumerate(a):
            if ch != '.': im.putpixel((x, y), tuple(max(0, min(255, int(v))) for v in f(PAL[ch], ch, x, y)) + (255,))
    return im
def anima(l, nome, f, n=16, ft=3):
    s = Image.new('RGBA', (16, 16 * n)); [s.paste(pinta(l, f(k / n)), (0, 16 * k)) for k in range(n)]; s.save(ITEM + nome + '.png'); json.dump({'animation': {'frametime': ft, 'interpolate': True}}, open(ITEM + nome + '.png.mcmeta', 'w'))
def f_guia(t):
    def f(c, ch, x, y):
        if ch in 'rRH': return mist(c, (255, 240, 255), .5 + .5 * math.sin(2 * math.pi * (t + (x + y) * .06)) if ch != 'H' else 0) if ch != 'r' else mist(c, (190, 120, 255), .5 + .5 * math.sin(2 * math.pi * t))
        faixa = max(0, 1 - abs((x + y) - (t * 60 - 8)) / 2.4); return mist(c, (255, 246, 210), (.75 if ch in 'oOY' else .28) * faixa) if ch != 'k' else c
    return f
def f_amp(t):
    def f(c, ch, x, y):
        if ch in 'sS': return mist(c, (255, 250, 210), .55 * max(0, math.sin(2 * math.pi * (t * 2 - y * .13 + (x % 2) * .2))))
        faixa = max(0, 1 - abs((x + y) - (t * 60 - 8)) / 2.4); return mist(c, (255, 250, 230), .7 * faixa) if ch in 'oOYG' else c
    return f
anima(GUIA, 'livro_da_soberania', f_guia); anima(AMP, 'ampulheta_do_renascimento', f_amp); anima(AMP1, 'ampulheta_do_renascimento_1', f_amp)
print('ok', {f: os.path.getsize(GUI + f) // 1024 for f in sorted(os.listdir(GUI))})
