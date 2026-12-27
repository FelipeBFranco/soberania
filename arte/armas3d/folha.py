import sys; from PIL import Image
from malha import atlas; from materiais import *; import armas, ver
nomes = sys.argv[2:] or list(armas.ARMAS); P = {n: armas.ARMAS[n]() for n in nomes}
T, B = atlas(P, armas.MATERIAIS); print(T.size, {n: sum(len(p.faces) for p in ps) for n, ps in P.items()})
W, H = 330, 760; F = Image.new('RGB', (W * 4 * len(nomes) if len(nomes) < 2 else W * 3 * len(nomes), H))
for i, n in enumerate(nomes):
    for j, v in enumerate((ver.vista(0), ver.vista(38, 14), ver.vista(90))): F.paste(ver.desenha(P[n], T, B, v, 17, (W, H), (0, 12.5, 0)), ((i * 3 + j) * W, 0))
F.save(sys.argv[1])
