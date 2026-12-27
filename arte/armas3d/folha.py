"""Folha de conferência fora do jogo. Uso: python folha.py saida.png arma [arma...]"""
import sys; from PIL import Image
from malha import atlas; import armas, ver
nomes = sys.argv[2:] or list(armas.ARMAS); P = {n: armas.ARMAS[n]() for n in nomes}
T, B = atlas(P, armas.MATERIAIS); print(T.size, {n: sum(len(p.faces) for p in ps) for n, ps in P.items()})
W, H = 420, 640; F = Image.new('RGB', (W * len(nomes), H * 2))
for i, n in enumerate(nomes):
    for j, v in enumerate((ver.vista(0), ver.vista(40, 16))): F.paste(ver.desenha(P[n], T, B, v, 15, (W, H), (-.0, 10, 0)), (i * W, j * H))
F.save(sys.argv[1])
