"""Gera tudo o que o jogo lê das armas 3D dos metais do reino: malhas, textura, brilho, ícones de 16 pixels e a posição em cada vista.
Uso, dentro de arte/armas3d: python gerar.py"""
import json, os
import numpy as np
from PIL import Image
from malha import atlas, rot
import armas, icones

ASSETS = '../../bridge/src/main/resources/assets/'
ACESOS = {'brasa', 'brasa_viva', 'energia', 'luz_violeta', 'sol', 'ciano', 'violeta', 'fratura'}
VARRE = {'marfim_lamina', 'marfim_lamina_clara', 'marfim_fio'}
LUZ = {'stiflerita': 'brasa', 'velarita': 'veio', 'soberanio': 'sol', 'coroa': 'sol'}


def malha(nome, partes, tam):
    """Cada face: 4 cantos (x, y, z em centésimos; u, v em centésimos de pixel), a normal em milésimos e as marcas 1 acesa, 2 brilha, 4 luz que varre."""
    fora = []
    for p in partes:
        faces = []
        for f in p.faces:
            for v, uv in zip(f.v - np.array(p.pivo), f.uv): faces += [round(float(a) * 100) for a in v] + [round(float(uv[0]) * tam[0] * 100), round(float(uv[1]) * tam[1] * 100)]
            faces += [round(float(a) * 1000) for a in f.n] + [(f.mat in ACESOS) | f.brilha << 1 | (f.mat in VARRE) << 2]
        fora.append({'nome': p.nome, 'pivo': [round(float(a), 3) for a in p.pivo], **{k: ([round(float(a), 3) for a in v] if k == 'abre' else [([round(float(c), 3) for c in a] if isinstance(a, tuple) else a) for a in v]) for k, v in p.mov.items()}, 'faces': faces})
    return {'luz': LUZ[nome.split('_')[-1]], 'textura': list(tam), 'partes': fora}


def vistas(nome):
    """A origem da malha é a mão. O punho fica no mesmo lugar e no mesmo ângulo da espada comum, só o tamanho muda."""
    espada = nome.startswith('espada'); meio = 12.5 if espada else 11.5 if nome.startswith('paxel') else 9.5
    def mao(gira, desloca, comum, escala, meu_giro):
        # onde o punho da espada comum (3, 3 no desenho) cai depois do giro dela
        R = rot('x', gira[0]) @ rot('y', gira[1]) @ rot('z', gira[2]); punho = R @ (np.array([-5, -5, 0.]) * comum)
        return {'rotation': meu_giro, 'translation': [round(float(a), 3) for a in np.array(desloca) + punho], 'scale': [escala] * 3}
    def centro(giro, desloca, escala):
        R = rot('x', giro[0]) @ rot('y', giro[1]) @ rot('z', giro[2]); return {'rotation': giro, 'translation': [round(float(a), 3) for a in np.array(desloca) - R @ (np.array([0, meio, 0.]) * escala)], 'scale': [escala] * 3}
    t, p = (.70, .44) if espada else (.70, .42) if nome.startswith('paxel') else (.72, .47)
    # A vista da esquerda é espelhada pelo jogo: vale o deslocamento já no lado direito.
    return {'thirdperson_righthand': mao((0, -90, 55), (0, 4, .5), .85, t, [0, -90, 10]), 'thirdperson_lefthand': mao((0, -90, 55), (0, 4, .5), .85, t, [0, 90, -10]),
            'firstperson_righthand': mao((0, -90, 25), (1.6, 3.6, -.6), .68, p, [0, -90, -20]), 'firstperson_lefthand': mao((0, -90, 25), (1.6, 3.6, -.6), .68, p, [0, 90, 20]),
            'ground': centro([0, 0, -45], (0, 3, 0), .42), 'fixed': centro([0, 180, -45], (0, 0, 0), .56), 'head': centro([0, 180, 0], (0, 14, 0), .7),
            'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}}


def grava(caminho, dado):
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    with open(caminho, 'w') as a: json.dump(dado, a, separators=(',', ':') if 'armas3d' in caminho else None, indent=None if 'armas3d' in caminho else 2, ensure_ascii=False); a.write('\n')


if __name__ == '__main__':
    P = {n: f() for n, f in armas.ARMAS.items()}; E = {n: f() for n, f in armas.EFEITOS.items()}; T, B = atlas({**P, **E}, armas.MATERIAIS)
    pasta = ASSETS + 'soberania_bridge/textures/item/'; os.makedirs(pasta, exist_ok=True); T.save(pasta + 'armas3d.png', optimize=True); B.convert('RGB').save(pasta + 'armas3d_brilho.png', optimize=True)
    for n, partes in P.items():
        grava(ASSETS + f'soberania_bridge/armas3d/{n}.json', malha(n, partes, T.size))
        grava(ASSETS + f'soberania/models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'soberania:item/{n}'}, 'display': vistas(n)})
        icones.icone(n).save(ASSETS + f'soberania/textures/item/{n}.png', optimize=True)
        print(n, 'faces', sum(len(p.faces) for p in partes), 'brilho', sum(f.brilha for p in partes for f in p.faces))
    for n, partes in E.items(): grava(ASSETS + f'soberania_bridge/armas3d/{n}.json', malha(n, partes, T.size))
    print('textura', T.size)
