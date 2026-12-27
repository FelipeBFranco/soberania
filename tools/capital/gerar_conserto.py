"""Escreve o conserto que leva a capital já erguida de uma planta à seguinte, bloco a bloco, sem reerguer nada.
Uso: python3 -I gerar_conserto.py antiga.schem nova.schem numero    (a antiga sai do git: git show <commit>:bridge/src/main/resources/capital/capital.schem)
O mod aplica cada conserto uma vez por mundo, em ordem, e só troca o bloco que ainda está como a planta antiga pôs. Folhas de porta vão em grupos: ou o grupo todo, ou nada."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
from comum import *

def main():
    (_, X, Y, Z, a), (_, *t, b) = ler_schem(sys.argv[1]), ler_schem(sys.argv[2]); n = int(sys.argv[3]); assert [X, Y, Z] == t, 'as duas plantas têm de ter o mesmo tamanho'
    ar = lambda s: 'minecraft:air' if s == 'soberania:marcador' else s
    d = {(i % X, i // (X * Z), i // X % Z): (ar(p), ar(q)) for i, (p, q) in enumerate(zip(a, b)) if ar(p) != ar(q)}
    porta = {c for c, s in d.items() if any('_door[' in e for e in s)}; grupo = {}
    for c in sorted(porta):                                                      # portas encostadas viram um grupo só
        if c in grupo: continue
        k = len(set(grupo.values())) + 1; fila = [c]; grupo[c] = k
        while fila:
            x, y, z = fila.pop()
            for q in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
                if q in porta and q not in grupo: grupo[q] = k; fila.append(q)
    linhas = ['    {"x": %d, "y": %d, "z": %d, "de": %s, "para": %s%s}' % (*c, *map(json.dumps, d[c]), ', "grupo": %d' % grupo[c] if c in grupo else '') for c in sorted(d, key=lambda c: (c[2] >> 4, c[0] >> 4, c[1], c))]
    destino = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../bridge/src/main/resources/capital/conserto-%d.json' % n)
    open(destino, 'w', encoding='utf-8').write('{\n  "largura": %d,\n  "comprimento": %d,\n  "trocas": [\n' % (X, Z) + ',\n'.join(linhas) + '\n  ]\n}\n'); print('%d trocas, %d grupos de porta' % (len(d), len(set(grupo.values()))))
if __name__ == '__main__': main()
