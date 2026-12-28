"""Monta uma folha com as peles dos moradores em pé, de frente e de costas, com o brilho aceso. Precisa de PIL e numpy.
Uso: python3 folha_de_peles.py saida.png [colunas] [nome ...]"""
import os, sys, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pincel import CAIXAS
DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../bridge/src/main/resources/assets/soberania_bridge/textures/entity/npc/')
LUGAR = {'cabeca': (-4, 0, -4), 'corpo': (-4, 8, -2), 'braco_d': (-8, 8, -2), 'braco_e': (4, 8, -2), 'perna_d': (-4, 20, -2), 'perna_e': (0, 20, -2)}   # x cresce para a esquerda dela, y para baixo, -z é a frente
LUZ = {'frente': 1, 'tras': 1, 'dir': .86, 'esq': .86, 'cima': 1.04, 'baixo': .6}

def boneco(px, aceso, giro, S=10, fino=False, incl=12):
    """px, aceso: 64x64x4. Projeção ortogonal com profundidade por pixel."""
    A, L = int(37 * S), int(22 * S); cor = np.zeros((A, L, 3)); al = np.zeros((A, L)); z = np.full((A, L), 1e9)
    g, i = math.radians(giro), math.radians(incl)
    def proj(p):
        x, y, w = p; X = x * math.cos(g) + w * math.sin(g); Z = -x * math.sin(g) + w * math.cos(g); Y = y * math.cos(i) + Z * math.sin(i) * -1; Z2 = Z * math.cos(i) + y * math.sin(i)
        return np.array([X * S + L / 2, Y * S + 3 * S, Z2])
    for fora in (0, 1):
        for parte, cx in CAIXAS.items():
            u, v, l, a, f = cx[fora]; bx, by, bz = LUGAR[parte]; lb = 3 if fino and parte.startswith('braco') else l
            if lb == 3 and parte == 'braco_d': bx += 1
            e = (.5 if parte == 'cabeca' else .25) if fora else 0; x0, y0, z0, x1, y1, z1 = bx - e, by - e, bz - e, bx + lb + e, by + a + e, bz + f + e; l = lb
            # canto da textura, direção de u e direção de v, para cada face (frente em -z; "dir" é a direita dela, x menor)
            for face, (U, V, w, h), o, du, dv in (
                ('frente', (u + f, v + f, l, a), (x0, y0, z0), (x1 - x0, 0, 0), (0, y1 - y0, 0)), ('tras', (u + 2 * f + l, v + f, l, a), (x1, y0, z1), (x0 - x1, 0, 0), (0, y1 - y0, 0)),
                ('dir', (u, v + f, f, a), (x0, y0, z1), (0, 0, z0 - z1), (0, y1 - y0, 0)), ('esq', (u + f + l, v + f, f, a), (x1, y0, z0), (0, 0, z1 - z0), (0, y1 - y0, 0)),
                ('cima', (u + f, v, l, f), (x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1)), ('baixo', (u + f + l, v, l, f), (x0, y1, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1))):
                O = proj(o); P = proj(np.add(o, du)) - O; Q = proj(np.add(o, dv)) - O; det = P[0] * Q[1] - P[1] * Q[0]
                if abs(det) < 1e-6: continue
                c = np.array([O, O + P, O + Q, O + P + Q]); xa, xb = max(0, int(c[:, 0].min())), min(L, int(c[:, 0].max()) + 2); ya, yb = max(0, int(c[:, 1].min())), min(A, int(c[:, 1].max()) + 2)
                yy, xx = np.mgrid[ya:yb, xa:xb]; dx, dy = xx + .5 - O[0], yy + .5 - O[1]; s = (dx * Q[1] - dy * Q[0]) / det; t = (dy * P[0] - dx * P[1]) / det
                ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1); tx = np.clip((s * w).astype(int), 0, w - 1) + U; ty = np.clip((t * h).astype(int), 0, h - 1) + V; T = px[ty, tx]; B = aceso[ty, tx]
                prof = O[2] + s * P[2] + t * Q[2]; ok &= (T[..., 3] > 0) & (prof < z[ya:yb, xa:xb]); k = LUZ[face]
                C = np.clip(T[..., :3] * k + B[..., :3] * (B[..., 3:] > 0) * .35, 0, 255)
                cor[ya:yb, xa:xb][ok] = C[ok]; al[ya:yb, xa:xb][ok] = 255; z[ya:yb, xa:xb][ok] = prof[ok]
    return Image.fromarray(np.dstack([cor, al]).astype('uint8'), 'RGBA')

def abrir(nome):
    a = np.array(Image.open(DIR + nome + '.png').convert('RGBA')).astype(float); b = DIR + nome + '_brilho.png'
    return a, np.array(Image.open(b).convert('RGBA')).astype(float) if os.path.exists(b) else np.zeros((64, 64, 4))
def fino(px): return px[24, 55, 3] == 0      # coluna que só o braço largo usa

if __name__ == '__main__':
    saida = sys.argv[1]; col = int(sys.argv[2]) if len(sys.argv) > 2 else 7
    nomes = sys.argv[3:] or sorted(f[:-4] for f in os.listdir(DIR) if f.endswith('.png') and not f.endswith('_brilho.png') and f != 'rei.png')
    S = 9; cw, ch = 40 * S, 41 * S; lin = -(-len(nomes) // col); folha = Image.new('RGB', (cw * col, ch * lin), (38, 34, 48)); d = ImageDraw.Draw(folha)
    try: letra = ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf', 20)
    except OSError: letra = ImageFont.load_default()
    for k, n in enumerate(nomes):
        x, y = k % col * cw, k // col * ch; d.rectangle((x + 3, y + 3, x + cw - 4, y + ch - 4), fill=(58, 53, 72))
        a, b = abrir(n)
        for j, giro in enumerate((-28, 152)):
            im = boneco(a, b, giro, S, fino(a)); folha.paste(im, (x + int((-.6 + j * 18.6) * S), y + 4), im)
        d.text((x + cw / 2, y + ch - 28), n, font=letra, fill=(236, 220, 180), anchor='ma')
    folha.save(saida)
