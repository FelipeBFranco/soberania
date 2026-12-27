"""Letreiros flutuantes da capital: onde ficam. Os textos estão nos arquivos de idioma do bridge (soberania_bridge.letreiro.<id> e <id>.linha).
Uso: python3 -I letreiros.py    (escreve bridge/src/main/resources/capital/letreiros.json; o conferir_capital.py prova que nada os tapa)
Não são blocos nem entidades: o cliente os desenha por cima da cidade, então nada os quebra, empurra ou apaga. Mudar um lugar aqui vale também na capital já erguida."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
from comum import nome_curto
# tipo: marco (visto de longe), predio (na entrada), ala (de compra ou de venda), banca (barraca), dentro (função de uma sala). cor: ouro ou mana.
# id, tipo, cor, (x, y, z) do centro, [pontos de onde tem de ser visto: x, y dos olhos, z]. Coordenadas da planta: a rua está em y 7.
OLHO = 8.62
def feira():
    """Dez bancas da galeria (oeste vende ao jogador, leste compra dele) e quatro da praça."""
    for i, (a, b) in enumerate((('feira_construcao', 'compra_colheitas'), ('feira_sementes', 'compra_minerios'), ('feira_pecas', 'compra_madeira_pedra'), ('feira_mana', 'compra_espolios'), ('feira_mantimentos', 'compra_curiosidades'))):
        z = 256.5 + 6 * i
        yield a, 'banca', 'ouro', (99.6, 11.7, z), [(103.5, OLHO, z)]
        yield b, 'banca', 'mana', (111.4, 11.7, z), [(107.5, OLHO, z)]
    yield 'feira_flores', 'banca', 'ouro', (103.6, 11.8, 195.5), [(109, OLHO, 195.5)]
    yield 'feira_criacao', 'banca', 'ouro', (152.4, 11.8, 221.5), [(147, OLHO, 221.5)]
    yield 'feira_armazem', 'banca', 'ouro', (114.5, 11.8, 230.4), [(114.5, OLHO, 225)]
    yield 'feira_reliquias', 'banca', 'ouro', (142.5, 11.8, 230.4), [(142.5, OLHO, 225)]
LETREIROS = [
    # norte: a cidadela
    ('cidadela', 'marco', 'ouro', (128.5, 26, 112), [(128.5, OLHO, 200), (128.5, 18.62, 124)]),
    ('sala_do_trono', 'dentro', 'ouro', (128.5, 23, 97), [(128.5, 18.62, 106)]),
    ('maquinas', 'dentro', 'ouro', (108.5, 21.2, 70.5), [(108.5, 18.62, 80)]),
    ('magia', 'dentro', 'mana', (148.5, 21.2, 70.5), [(148.5, 18.62, 80)]),
    ('armas', 'dentro', 'ouro', (135.5, 21.2, 112.5), [(132, 18.62, 120)]),
    ('ala_das_maquinas', 'dentro', 'ouro', (100.8, 22, 60.5), [(107, 18.62, 60.5)]),
    ('ala_do_cristal', 'dentro', 'mana', (156.2, 22, 60.5), [(150, 18.62, 60.5)]),
    # noroeste: a academia
    ('santuario', 'predio', 'mana', (52, 13.6, 155), [(52, OLHO, 168)]),
    ('biblioteca', 'predio', 'mana', (65.5, 11.8, 142.5), [(62.5, OLHO, 148)]),
    ('observatorio', 'predio', 'mana', (34.5, 12.2, 124.5), [(37, OLHO, 131)]),
    ('casas_de_mago', 'predio', 'mana', (40, 13, 201), [(46, OLHO, 208)]),
    ('guilda', 'predio', 'ouro', (66, 13.6, 200.5), [(74, OLHO, 208)]),
    ('contratos', 'dentro', 'ouro', (64.5, 10.9, 182.2), [(64.5, OLHO, 191)]),
    # nordeste: a indústria
    ('casa_de_forca', 'predio', 'ouro', (188.5, 12.4, 136), [(188.5, OLHO, 146)]),
    ('fabrica', 'predio', 'ouro', (222.5, 12.4, 146), [(218, OLHO, 152)]),
    ('porto', 'predio', 'ouro', (216, 12, 156.5), [(212, OLHO, 168)]),
    ('forja', 'predio', 'ouro', (191.5, 14.6, 199), [(191.5, OLHO, 208)]),
    ('estacao', 'predio', 'ouro', (224.5, 13.6, 203), [(214, OLHO, 208)]),
    # leste e oeste: junto da avenida
    ('taverna', 'predio', 'ouro', (70, 13.8, 215.5), [(80, OLHO, 208)]),
    ('quartel', 'predio', 'ouro', (37, 12.6, 215), [(46, OLHO, 208)]),
    ('laboratorio', 'predio', 'mana', (188, 12.6, 215), [(178, OLHO, 208)]),
    ('estufas', 'dentro', 'mana', (190.5, 10.8, 234.5), [(200, OLHO, 234.5)]),
    ('dirigivel', 'predio', 'mana', (221.5, 12.6, 230.5), [(216, OLHO, 222)]),
    # a praça
    ('cambio', 'banca', 'ouro', (103.6, 11.8, 221.5), [(109, OLHO, 221.5)]),
    ('mapas', 'banca', 'ouro', (152.4, 11.8, 195.5), [(147, OLHO, 195.5)]),
    ('engrenagem', 'dentro', 'mana', (120.5, 10.2, 225.5), [(120.5, OLHO, 218)]),
    # sul: feira, padaria, casas e jardins
    ('feira', 'predio', 'ouro', (105.5, 15.6, 250.5), [(112, OLHO, 240)]),
    ('feira', 'predio', 'ouro', (105.5, 15.2, 286.8), [(112, OLHO, 290)]),
    ('ala_comprar', 'ala', 'ouro', (102, 13.2, 252.2), [(105.5, OLHO, 247)]),
    ('ala_vender', 'ala', 'mana', (109, 13.2, 252.2), [(105.5, OLHO, 247)]),
    ('ala_comprar', 'ala', 'ouro', (102, 13.2, 285.4), [(105.5, OLHO, 290)]),
    ('ala_vender', 'ala', 'mana', (109, 13.2, 285.4), [(105.5, OLHO, 290)]),
    ('padaria', 'predio', 'ouro', (117.6, 12.4, 302), [(125, OLHO, 294)]),
    ('moradias', 'predio', 'ouro', (51.5, 13, 250), [(60, OLHO, 249.5)]),
    ('moradias', 'predio', 'ouro', (153, 13, 250), [(145, OLHO, 249.5)]),
    ('jardins', 'predio', 'mana', (200, 12.4, 254), [(190, OLHO, 249.5)]),
    ('estufa_imperial', 'predio', 'mana', (187.5, 12.4, 284), [(187.5, OLHO, 278)]),
    ('moinho', 'predio', 'ouro', (213.5, 11.8, 304.5), [(206, OLHO, 304.5)]),
    # os portões
    ('portao_norte', 'predio', 'ouro', (128.5, 13, 6), [(128.5, OLHO, 16)]),
    ('portao_sul', 'predio', 'ouro', (128.5, 13, 331), [(128.5, OLHO, 316)]),
    ('portao_oeste', 'predio', 'ouro', (6, 13, 208.5), [(18, OLHO, 208.5)]),
    ('portao_leste', 'predio', 'ouro', (251, 13, 208.5), [(236, OLHO, 208.5)]),
] + list(feira())
DESTINO = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../bridge/src/main/resources/')
IDIOMAS = [os.path.join(DESTINO, 'assets/soberania_bridge/lang/%s.json' % l) for l in ('pt_br', 'en_us')]
def gravar():
    linhas = ['    {"id": "%s", "tipo": "%s", "cor": "%s", "x": %s, "y": %s, "z": %s}' % (i, t, c, *p) for i, t, c, p, _ in LETREIROS]
    open(os.path.join(DESTINO, 'capital/letreiros.json'), 'w', encoding='utf-8').write('{\n  "largura": 257,\n  "comprimento": 337,\n  "letreiros": [\n' + ',\n'.join(linhas) + '\n  ]\n}\n')
TRANSPARENTE = ('light', 'marcador', 'fern', 'grass', 'tulip', 'allium', 'orchid', 'bluet', 'daisy', 'cornflower', 'lily_of_the_valley', 'poppy')
def livre(s): return s is None or nome_curto(s).endswith(TRANSPARENTE) and 'glass' not in nome_curto(s)
def errados(grade):
    """[(id, motivo)]: tapado, dentro de bloco, sem texto ou diferente do que está no jar."""
    r = []; textos = [json.load(open(a, encoding='utf-8')) for a in IDIOMAS]
    for i, _, _, (x, y, z), olhos in LETREIROS:
        for k in ('soberania_bridge.letreiro.' + i, 'soberania_bridge.letreiro.%s.linha' % i):
            if not all(t.get(k) for t in textos): r.append((i, 'sem texto: ' + k))
        for a, b, c in olhos:
            n = int(max(abs(x - a), abs(y - b), abs(z - c)) * 8) + 1
            for k in range(n + 1):
                q = tuple(int(u + (v - u) * k / n) for u, v in ((a, x), (b, y), (c, z)))
                if not livre(grade.get(q)): r.append((i, 'tapado por %s em %s, visto de %s' % (grade[q].split('[')[0], q, (a, b, c)))); break
    try: jar = json.load(open(os.path.join(DESTINO, 'capital/letreiros.json'), encoding='utf-8'))['letreiros']
    except FileNotFoundError: jar = []
    if [(t['id'], t['tipo'], t['cor'], t['x'], t['y'], t['z']) for t in jar] != [(i, t, c, *p) for i, t, c, p, _ in LETREIROS]: r.append(('letreiros.json', 'desatualizado: rode letreiros.py'))
    return r
if __name__ == '__main__': gravar(); print(len(LETREIROS), 'letreiros')
