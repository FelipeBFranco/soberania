"""Lista as tumbas do mod antigo (GraveStone) que ainda estão de pé num mundo. Só lê. Uso: python -I tools/procurar_tumbas_antigas.py <pasta do mundo>

Enquanto aparecer alguma, o mod antigo tem que continuar no pack: sem ele, a tumba some com os itens dentro.
Rode com o servidor parado, ou numa cópia do mundo.
"""
import glob, gzip, os, struct, sys, zlib
sys.stdout.reconfigure(encoding='utf-8')
if len(sys.argv) != 2 or not os.path.exists(os.path.join(sys.argv[1], 'level.dat')): sys.exit(__doc__)

def ler(b):
    """NBT em dicionários e listas; os vetores de números são pulados."""
    p = 0
    def num(f, n):
        nonlocal p
        v = struct.unpack_from('>' + f, b, p)[0]; p += n; return v
    def texto():
        nonlocal p
        n = num('H', 2); p += n; return b[p - n:p].decode('utf-8', 'replace')
    def valor(t):
        nonlocal p
        if t in (1, 2, 3, 4, 5, 6): return num('bhiqfd'[t - 1], (1, 2, 4, 8, 4, 8)[t - 1])
        if t in (7, 11, 12): n = num('i', 4); p += n * {7: 1, 11: 4, 12: 8}[t]; return None
        if t == 8: return texto()
        if t == 9: i = num('b', 1); return [valor(i) for _ in range(num('i', 4))]
        d = {}
        while (i := num('b', 1)): n = texto(); d[n] = valor(i)
        return d
    num('b', 1); texto(); return valor(10)

achadas, ruins = [], 0
for f in sorted(glob.glob(os.path.join(sys.argv[1], '**', 'region', '*.mca'), recursive=True)):
    r = open(f, 'rb').read()
    for i in range(1024 if len(r) >= 8192 else 0):
        o = int.from_bytes(r[i * 4:i * 4 + 3], 'big') * 4096
        if not o: continue
        try:
            n, tipo = struct.unpack_from('>iB', r, o); c = r[o + 5:o + 4 + n]
            c = {1: gzip.decompress, 2: zlib.decompress, 3: bytes}[tipo](c)
            if b'gravestone:gravestone' not in c: continue
            for e in ler(c).get('block_entities', []):
                if e.get('id') == 'gravestone:gravestone': achadas.append((os.path.relpath(os.path.dirname(os.path.dirname(f)), sys.argv[1]), e['x'], e['y'], e['z'], bool(e.get('Death'))))
        except Exception as e: ruins += 1; print(f'aviso: pedaço {i} de {os.path.basename(f)} não foi lido: {e!r}')
for d, x, y, z, m in achadas: print(f'{"mundo normal" if d == "." else d}: {x} {y} {z}' + ('' if m else ' (enfeite, sem morte guardada)'))
print(f'{len(achadas)} tumba(s) antiga(s)' + (f'; {ruins} pedaço(s) sem ler: não conclua que acabou' if ruins else ''))
