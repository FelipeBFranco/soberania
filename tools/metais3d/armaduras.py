"""As armaduras dos três metais do reino, em 3D. Uso: python tools/metais3d/armaduras.py [folha.png]
Escreve, no soberania_bridge, a forma (models/armor/<metal>.json) e a textura de cada metal, e os ícones do inventário. Quem veste no jogo é o RoyalArmorModel.java.

Cada peça fica presa a um membro e à vaga dela (elmo, peitoral, calca, botas). "mov" é o nome do movimento que o jogo dá a ela; "fase", o atraso da luz."""
import json, os, sys
from forma import *
AQUI = os.path.dirname(os.path.abspath(__file__)); RAIZ = os.path.join(AQUI, '../../bridge/src/main/resources/assets/')
E, P, C, B = 'elmo', 'peitoral', 'calca', 'botas'

GRAFITE = rampa('#0d0e13', '#1b1d25', '#2c2f39', '#414652', '#5c6371', '#808997', '#aab3bf')
CARVAO = rampa('#07080b', '#101116', '#1a1b22', '#262831', '#353842', '#494d59', '#626874')
OURO_VELHO = rampa('#2f1c0c', '#573714', '#83571f', '#ae7a2e', '#d3a146', '#f0ca74', '#ffeab0')
BRASA = ((255, 236, 170), (255, 158, 52), (214, 76, 20))

ROXO = rampa('#1a0a33', '#2f1457', '#4a2483', '#6a3bb0', '#8f5ed6', '#b88cf0', '#e2c8ff')
NOITE = rampa('#0d0620', '#180c35', '#26144d', '#372067', '#4b3083', '#6547a0', '#8766bd')
PRATA = rampa('#2d3150', '#4a5078', '#6f76a2', '#98a0c8', '#bfc7e6', '#e0e6fa', '#ffffff')
CIANO = rampa('#0b3556', '#125a82', '#1f87ae', '#38b4d2', '#6cdcec', '#aef4fa', '#f0ffff')
MANA = ((236, 255, 255), (120, 236, 250), (52, 172, 226))

MARFIM = rampa('#7d6a58', '#a8937a', '#cdbc9f', '#e6d9bf', '#f5ecd8', '#fdf9ee', '#ffffff')
OURO = rampa('#5a3208', '#8a5410', '#bb7d1c', '#e0a52f', '#f6c94f', '#ffe68c', '#fffbd8')
VIOLETA = rampa('#200a40', '#381466', '#54248f', '#7439b8', '#9a5cdc', '#c08cf4', '#e6ccff')
SOL = ((255, 252, 226), (255, 222, 120), (240, 168, 52))
ALMA = ((250, 232, 255), (206, 132, 255), (140, 66, 226))


def stiflerita():
    """Forja e muralha: chapa grossa em camadas, rebite, e a brasa que aparece pelas frestas."""
    j = Jogo('stiflerita'); chapa, escura, ouro = metal(GRAFITE, 0, .12, .04), metal(CARVAO, .2, .1), metal(OURO_VELHO, .2, .08); fogo = aceso(BRASA)
    racha = traco(BRASA, ['+.........', '##........', '.+##......', '...+##....', '.....+##..', '.......+#.'], True); racha2 = traco(BRASA, ['.......+#', '.....+##.', '...+##...', '.+##.....'], True); fenda = traco(BRASA, ['+....', '#+...', '.#...', '.##+.', '...#.', '...+#'], True)
    respiro = traco(BRASA, ['###', '...', '+++', '...', 'ooo'], True)
    fo, foB, reb, sul = friso(OURO_VELHO), friso(OURO_VELHO, 'b'), rebites(OURO_VELHO), sulco(GRAFITE)
    # elmo fechado: duas chapas em quilha, a fresta dos olhos acesa e a sobrancelha de muralha
    p = j.peca('casco', 'head', E); p.caixa(-4.5, 4.5, -9, -5.5, -4.5, 4.5, chapa); p.caixa(-5, 5, -7.5, .5, -2.5, 5, chapa, so('de', sul), so('t', sulco(GRAFITE, 2)), so('t', veio(BRASA, 5)))
    p.caixa(-3.5, 3.5, -10, -9, -4, 4, chapa, so('ftde', foB))
    p = j.peca('crista', 'head', E, fase=.1); p.caixa(-1, 1, -12, -9, -5.5, -1, escura, so('cf', friso(OURO_VELHO, 'lr')), so('de', traco(BRASA, ['#+#+#'], True))); p.caixa(-1, 1, -11.5, -8, -1, 3, escura, so('c', friso(OURO_VELHO, 'lr')), so('de', traco(BRASA, ['#+#+#'], True))); p.caixa(-1, 1, -10.5, -5, 3, 6, escura, so('ct', friso(OURO_VELHO, 'lr')))
    a = j.peca('face', 'head', E, o=(0, -7.5, -6), g=(0, -24, 0), fase=.05); a.caixa(-5.5, 0, 0, 2.5, 0, 1.5, chapa, so('d', foB)); a.caixa(-5, -.5, 2.5, 3.5, .5, 1, fogo); a.caixa(-5.5, 0, 3.5, 8.5, 0, 1.5, chapa, so('f', friso(OURO_VELHO, 'tb')), so('f', traco(BRASA, ['#.#.#', '#.#.#', '+.+.+', 'o.o.o'], True)))
    b = j.peca('sobrancelha', 'head', E, o=(0, -6, -6.5), g=(8, -24, -5)); b.caixa(-6, .5, -1, .5, -1, 1.5, chapa, so('cfd', foB))
    c = j.peca('orelha', 'head', E, o=(-5, -5, 1)); c.caixa(-1, 0, -2.5, 2.5, -2, 2, chapa, so('d', fo)); c.caixa(-1.5, -1, -1, 1, -1, 1, ouro)
    j.espelhar(a, b, c)
    p = j.peca('nuca', 'head', E, o=(0, 0, 4.5), g=(24, 0, 0)); p.caixa(-5, 5, -1, 1, 0, 1.5, chapa, so('tde', foB)); p.caixa(-5.5, 5.5, .5, 2.5, .5, 2, chapa, so('tde', foB), so('t', rebites(OURO_VELHO, 5, 1)))

    # peitoral: quilha com a boca da forja no meio
    p = j.peca('couraca', 'body', P); p.caixa(-4.5, 4.5, -.5, 8, -3, 3, chapa, so('t', sul)); p.caixa(-5, 5, 7, 9, -3.5, 3.5, chapa, so('ftde', foB)); p.caixa(-4.5, 4.5, 8.5, 10.5, -3, 3, escura, so('ftde', foB))
    a = j.peca('quilha', 'body', P, o=(0, 0, -5), g=(0, -22, 0), fase=.05); a.caixa(-5, 0, 0, 4, 0, 2, chapa, so('fc', friso(OURO_VELHO, 'tl')), so('f', racha)); a.caixa(-4.5, 0, 4, 6.5, .5, 2, chapa, so('f', foB), so('f', racha2)); a.caixa(-4, 0, 6.5, 8, 1, 2, escura, so('f', foB))
    j.espelhar(a)
    p = j.peca('forja', 'body', P, o=(0, 3.5, -5.5), g=(0, 0, 45)); p.caixa(-2, 2, -2, 2, -.5, 1.5, ouro, so('f', fo)); p.caixa(-1.5, 1.5, -1.5, 1.5, -1, -.5, escura, so('f', grade(BRASA, CARVAO, 3)))
    p = j.peca('gola', 'body', P); p.caixa(-4.5, 4.5, -1.5, .5, -4, -2.5, chapa, so('fc', foB)); p.caixa(-6, -4.5, -2.5, .5, -4, 4, chapa, so('dc', foB)); p.caixa(4.5, 6, -2.5, .5, -4, 4, chapa, so('ec', foB)); p.caixa(-5, 5, -2.5, .5, 3, 4.5, chapa, so('tc', foB))
    a = j.peca('chamine', 'body', P, o=(-2.5, 1, 3), g=(-10, 0, -7), mov='costas', fase=.6); a.caixa(-1.5, 1.5, -4.5, 7, 0, 3, escura, so('td', respiro)); a.caixa(-2, 2, -5.5, -4, -.5, 3.5, chapa, so('ftde', fo)); a.caixa(-1.5, 1.5, -6, -5.5, 0, 3, fogo); a.caixa(-2, 2, .5, 2, -.5, 3.5, ouro); a.caixa(-2, 2, 5, 6.5, -.5, 3.5, ouro)
    j.espelhar(a)
    p = j.peca('costa', 'body', P, fase=.4); p.caixa(-1, 1, 0, 9, 3, 4, ouro, so('t', veio(BRASA, 3)))
    # ombreira em três telhas e o muro que protege o pescoço
    a = j.peca('ombreira', 'right_arm', P, o=(-.5, -1.5, 0), g=(0, 0, 9), mov='ombro'); a.caixa(-6.5, 2, -3, 0, -4, 4, chapa, so('ftd', foB), so('ftd', rebites(OURO_VELHO))); a.caixa(-5, 1, -4, -3, -3, 3, chapa, so('c', sul)); a.caixa(-3, -1.5, -4.5, .5, -4.5, 4.5, ouro)
    b = j.peca('ombreira2', 'right_arm', P, o=(-1, 0, 0), g=(0, 0, 6), mov='ombro', i=1, fase=.2); b.caixa(-5.5, 1.5, -.5, 2, -3.5, 3.5, chapa, so('ftd', foB), so('d', traco(BRASA, ['#+#+#+#+#'], True)))
    c = j.peca('ombreira3', 'right_arm', P, o=(-1, 2, 0), g=(0, 0, 3), mov='ombro', i=2); c.caixa(-4, 1.5, -.5, 2, -3, 3, chapa, so('ftd', foB))
    d = j.peca('muro', 'right_arm', P, o=(-5.5, -4, 0), g=(0, 0, -16), mov='ombro', fase=.4); d.caixa(-1, .5, -3.5, 1.5, -3, 3, chapa, so('de', fo), so('de', traco(BRASA, ['#...#', '#+.+#', '+#+#+', '.+#+.'], True))); d.caixa(-1.5, 1, -4.5, -3.5, -1, 1, ouro); d.caixa(-1.5, 1, -4, -3, -3.5, -2, ouro); d.caixa(-1.5, 1, -4, -3, 2, 3.5, ouro)
    e = j.peca('manopla', 'right_arm', P, fase=.5); e.caixa(-3.5, 1.5, 3.5, 5.5, -2.5, 2.5, escura); e.caixa(-3.5, 1.5, 5, 9.5, -3, 3, chapa, so('ftd', friso(OURO_VELHO, 'tb')), so('ft', fenda)); e.caixa(-4.5, -3.5, 4, 9, -2, 2, chapa, so('d', fo), so('d', traco(BRASA, ['#+#', '...', '#+#', '...', '#+#'], True))); e.caixa(-4, -3, 9, 10.5, -1.5, 1.5, ouro); e.caixa(-3.5, 1.5, 9, 10.5, -2.5, 2.5, escura, so('ftd', rebites(OURO_VELHO, 3, 1)))
    j.espelhar(a, b, c, d, e)

    # calça: cinto e saia de placas
    p = j.peca('cinto', 'body', C); p.caixa(-5, 5, 10, 12, -3, 3, escura, so('ftde', rebites(OURO_VELHO, 4, 1))); p.caixa(-1.5, 1.5, 9.5, 12.5, -4, -3, ouro, so('f', traco(BRASA, ['+#', '#+'], True)))
    a = j.peca('coxa', 'right_leg', C); a.caixa(-2.5, 2, 0, 7, -2.5, 2.5, escura)
    b = j.peca('saia', 'right_leg', C, o=(0, -.5, -2.5), g=(-10, 0, 0), mov='saia'); b.caixa(-3, 1.5, 0, 3, -1, .5, chapa, so('fd', foB), so('f', reb)); b.caixa(-3, 1.5, 2.5, 5, -1.5, .5, chapa, so('fd', foB)); b.caixa(-2.5, 1, 4.5, 7, -2, 0, chapa, so('fd', foB), so('f', traco(BRASA, ['#+.+#'], True)))
    c = j.peca('saia_lado', 'right_leg', C, o=(-2.5, -.5, 0), g=(0, 0, 10), mov='saia', i=1, fase=.3); c.caixa(-1, .5, 0, 3, -3, 3, chapa, so('dft', foB), so('d', reb)); c.caixa(-1.5, .5, 2.5, 5, -3, 3, chapa, so('dft', foB)); c.caixa(-2, 0, 4.5, 7.5, -2.5, 2.5, chapa, so('dft', foB), so('d', traco(BRASA, ['#+.+#'], True)))
    d = j.peca('saia_tras', 'right_leg', C, o=(0, -.5, 2.5), g=(10, 0, 0), mov='saia', i=2); d.caixa(-3, 1.5, 0, 3, -.5, 1, chapa, so('td', foB), so('t', reb)); d.caixa(-3, 1.5, 2.5, 5, -.5, 1.5, chapa, so('td', foB)); d.caixa(-2.5, 1, 4.5, 7, 0, 2, chapa, so('td', foB))
    e = j.peca('joelho', 'right_leg', C, o=(0, 6.5, -2.5)); e.caixa(-2.5, 2, -1, 2, -1.5, .5, chapa, so('f', fo)); e.caixa(-1.5, 1, -1.5, 1, -2.5, -1.5, ouro)
    j.espelhar(a, b, c, d, e)

    # botas: greva com aba e bico em camadas
    a = j.peca('greva', 'right_leg', B, fase=.2); a.caixa(-3, 2, 7.5, 11, -3, 3, chapa, so('ftd', sul)); a.caixa(-3.5, 2, 6.5, 8, -3.5, 3.5, chapa, so('ftdc', fo)); a.caixa(-1.5, .5, 7.5, 11, -4, -3, chapa, so('f', friso(OURO_VELHO, 'lr')), so('f', veio(BRASA, 1)))
    b = j.peca('pe', 'right_leg', B); b.caixa(-3, 2, 10.5, 12.5, -3.5, 3.5, escura, so('ftd', foB)); b.caixa(-2.5, 1.5, 10, 12, -5, -3, chapa, so('fc', fo)); b.caixa(-2, 1, 11, 12.5, -6, -5, ouro); b.caixa(-4, -3, 9, 12, -1, 2, chapa, so('d', fo))
    j.espelhar(a, b)
    return j


def bico(p, y0, y1, l, mat):
    """Lasca no eixo da peça: engrossa um pouco, afina em degraus e acaba em ponta, para cima (y1 menor que y0)."""
    a = y0 - y1; q = lambda v: max(.5, round(v * 2) / 2); y = y0
    for alt, larg in ((.12, .7), (.36, 1), (.24, .75), (.16, .5), (.12, .25)):
        h, m = q(a * alt), q(l * larg); p.caixa(-m / 2, m / 2, y - h, y, -m / 2, m / 2, mat); y -= h


def velarita():
    """Cristal e feitiço: lâminas finas, estilhaços que flutuam e a mana correndo do peito para as pontas."""
    j = Jogo('velarita'); chapa, escura, prata = metal(ROXO, -.3, .06), metal(NOITE, .2, .05), metal(PRATA, .2, .05); pedra = cristal(CIANO, MANA); lilas = cristal(ROXO, ((250, 230, 255), (206, 150, 255), (150, 92, 232))); tecido = pano(NOITE)
    fp, fpB = friso(PRATA), friso(PRATA, 'b')
    # elmo: capuz de lâminas, com a coroa de cristais jogada para trás
    p = j.peca('casco', 'head', E); p.caixa(-4.5, 4.5, -9, -6, -4.5, 4.5, chapa, so('ftde', friso(PRATA, 'b'))); p.caixa(-3.5, 3.5, -10, -9, -3, 4.5, chapa); p.caixa(-4.5, 4.5, -6, 0, 3.5, 5, chapa, so('t', veio(MANA, 2, 2))); p.caixa(-5, -4, -6, -1, -1, 4, chapa, so('d', fpB)); p.caixa(4, 5, -6, -1, -1, 4, chapa, so('e', fpB))
    p = j.peca('testeira', 'head', E, o=(0, -6.5, -4.5), g=(-8, 0, 0)); p.caixa(-2.5, 2.5, -2, 1, -1, .5, prata); p.caixa(-1, 1, -4.5, 2, -1.5, 0, chapa, so('f', fp))
    p = j.peca('gema', 'head', E, o=(0, -7, -6), g=(0, 0, 45), fase=.05); p.caixa(-1, 1, -1, 1, -.5, 1, pedra)
    a = j.peca('face', 'head', E, o=(-4.5, -4, -2), g=(0, 12, 0), fase=.3); a.caixa(-.5, .5, -2, 3, -3, 1, chapa, so('d', fp)); a.caixa(-.5, .5, 3, 4.5, -3, -1.5, prata)
    b = j.peca('lamina', 'head', E, o=(-4.5, -6.5, 0), g=(-62, 0, -14), fase=.3, mov='brilho', roda=45); bico(b, 1, -9, 2, pedra)
    c = j.peca('lamina2', 'head', E, o=(-4, -8.5, 0), g=(-50, 0, -20), fase=.4, mov='brilho', roda=45, i=1); bico(c, 1, -7.5, 2, lilas)
    d = j.peca('lamina3', 'head', E, o=(-4.5, -4, 1), g=(-78, 0, -10), fase=.5, mov='brilho', roda=45, i=2); bico(d, 1, -6, 1.5, pedra)
    j.espelhar(a, b, c, d)
    p = j.peca('lamina_meio', 'head', E, o=(0, -9.5, 0), g=(-52, 0, 0), fase=.35, mov='brilho', roda=45); bico(p, 1, -9, 2, pedra)

    # peitoral: gola alta, placas em V e o cristal no coração
    p = j.peca('couraca', 'body', P); p.caixa(-4.5, 4.5, -.5, 7, -2.5, 2.5, chapa, so('t', veio(MANA, 1, 3))); p.caixa(-4, 4, 7, 10.5, -2.5, 2.5, escura, so('ft', traco(((190, 150, 255), (140, 96, 226), (90, 56, 170)), ['+.....+', '.+...+.', '..+.+..', '...#...'], False)))
    a = j.peca('v', 'body', P, o=(0, 0, -3.5), g=(0, -16, 0), fase=.15); a.caixa(-5, -.5, 0, 3, 0, 1.5, chapa, so('f', fp)); a.caixa(-4, -.5, 2.5, 5.5, 0, 1.5, chapa, so('f', fp)); a.caixa(-2.5, -.5, 5, 8, 0, 1.5, chapa, so('f', fp))
    j.espelhar(a)
    p = j.peca('coracao', 'body', P, o=(0, 3, -4), g=(0, 0, 45), fase=0); p.caixa(-2, 2, -2, 2, -.5, 1, prata, so('f', fp)); p.caixa(-1.5, 1.5, -1.5, 1.5, -1.5, -.5, pedra)
    p = j.peca('coracao_ponta', 'body', P, o=(0, 6, -4), fase=.1); p.caixa(-.5, .5, -.5, 3, -.5, .5, pedra)
    p = j.peca('gola', 'body', P, o=(0, .5, 4), g=(-30, 0, 0), fase=.25); p.caixa(-5.5, 5.5, -5.5, 1, 0, 1, chapa, so('tf', fp), so('tf', veio(MANA, 2, 2))); p.caixa(-3, 3, -7, -5.5, 0, 1, chapa, so('tf', friso(PRATA, 'tlr')))
    a = j.peca('gola_lado', 'body', P, o=(-5.5, .5, 3.5), g=(-8, 14, -26), fase=.3); a.caixa(-.5, .5, -4, 1, -6, 0, chapa, so('de', fp)); a.caixa(-.5, .5, -5.5, -4, -3, 0, chapa, so('de', friso(PRATA, 'tlr')))
    j.espelhar(a)
    for k, (g, r, t) in enumerate(((0, 4, 12), (-32, 4, 11), (32, 4, 11), (-64, 4, 9), (64, 4, 9), (-98, 4, 6.5), (98, 4, 6.5))):   # leque atrás das costas, cada um solto no ar
        w = math.radians(g); p = j.peca('orbita%d' % k, 'body', P, o=(r * math.sin(w), 4 - r * math.cos(w), 7), g=(-10, 0, g), mov='orbita', i=k, fase=.4 + .08 * k, roda=45); bico(p, 0, -t, 2.5 if k < 3 else 2, pedra if k in (0, 3, 4) else lilas)
    p = j.peca('nucleo', 'body', P, o=(0, 4, 5.5), g=(0, 0, 45), mov='costas', fase=.35); p.caixa(-1.5, 1.5, -1.5, 1.5, -.5, .5, prata, so('ft', fp)); p.caixa(-1, 1, -1, 1, .5, 1, pedra); p.caixa(-1, 1, -1, 1, -2.5, -.5, escura)
    a = j.peca('ombreira', 'right_arm', P, o=(-.5, -1.5, 0), g=(0, 0, 12), fase=.35); a.caixa(-4.5, 2, -2, 0, -3.5, 3.5, chapa, so('cftd', fp)); a.caixa(-4, 1.5, 0, 2, -3, 3, escura, so('ftd', fpB)); a.caixa(-3, 0, -2.5, -2, -2, 2, prata)
    b = j.peca('estilhaco', 'right_arm', P, o=(-3, -3, 0), g=(0, 0, -30), fase=.5, mov='brilho', roda=45); bico(b, 1.5, -8, 2.5, pedra)
    c = j.peca('estilhaco2', 'right_arm', P, o=(-2.5, -3, -2), g=(18, 0, -48), fase=.55, mov='brilho', roda=45, i=1); bico(c, 1.5, -5.5, 2, lilas)
    d = j.peca('estilhaco3', 'right_arm', P, o=(-2.5, -3, 2.5), g=(-20, 0, -44), fase=.6, mov='brilho', roda=45, i=2); bico(d, 1.5, -6.5, 2, pedra)
    e = j.peca('manopla', 'right_arm', P, fase=.6); e.caixa(-3.5, 1.5, 2, 4, -2.5, 2.5, escura); e.caixa(-3.5, 1.5, 4, 9.5, -2.5, 2.5, chapa, so('ftd', fp), so('ft', veio(MANA, 2))); e.caixa(-3.5, 1.5, 9.5, 10.5, -2.5, 2.5, escura); e.caixa(-4, 1.5, 3.5, 5, -3, 3, prata)
    f = j.peca('lamina_braco', 'right_arm', P, o=(-3.5, 8, 0), g=(0, 0, -10), fase=.7, mov='brilho', roda=45); bico(f, 1, -7, 2, pedra)
    j.espelhar(a, b, c, d, e, f)

    # calça: tecido na frente e a cauda atrás
    p = j.peca('cinto', 'body', C, fase=.3); p.caixa(-4.5, 4.5, 10, 12, -2.5, 2.5, chapa, so('ftde', friso(PRATA, 'tb'))); p.caixa(-1.5, 1.5, 9.5, 12.5, -3.5, -2.5, prata, so('f', traco(MANA, ['.#.', '#+#', '.#.'], False)))
    runas = traco(MANA, ['.#.', '#.#', '.#.', '...', '#.#', '.#.', '...', '.#.', '###'], False)
    p = j.peca('frente', 'body', C, o=(0, 12, -3), g=(-4, 0, 0), mov='frente', fase=.4); p.caixa(-2, 2, 0, 8, -.5, 0, tecido, so('ft', friso(PRATA, 'lrb')), so('f', runas))
    q = j.peca('cauda', 'body', C, o=(0, 11.5, 2.5), g=(8, 0, 0), mov='cauda', fase=.5); q.caixa(-4.5, 4.5, 0, 5, 0, .5, tecido, so('ft', friso(PRATA, 'lr')))
    a = j.peca('cauda2', 'body', C, o=(-2.5, 5, 0), g=(5, 0, 4), mov='cauda', i=1, fase=.6, mae=q); a.caixa(-2, 2, 0, 6.5, 0, .5, tecido, so('ft', friso(PRATA, 'lrb')), so('t', runas))
    j.espelhar(a); j.pecas[-1].mae = q
    a = j.peca('coxa', 'right_leg', C, fase=.4); a.caixa(-2.5, 2, 0, 7.5, -2.5, 2.5, escura); a.caixa(-2.5, 1.5, 1, 6, -3, -2.5, chapa, so('f', fp), so('f', veio(MANA, 2)))
    b = j.peca('quadril', 'right_leg', C, o=(-2.5, -.5, 0), g=(0, 0, 12), mov='saia', i=1); b.caixa(-1, 0, 0, 6, -2.5, 2.5, chapa, so('d', fp)); b.caixa(-1, 0, 6, 7.5, -1.5, 1.5, chapa, so('d', friso(PRATA, 'lrb')))
    c = j.peca('joelho', 'right_leg', C, o=(0, 6.5, -3), g=(0, 0, 45), fase=.55); c.caixa(-1.5, 1.5, -1.5, 1.5, -1, .5, prata); c.caixa(-1, 1, -1, 1, -1.5, -1, pedra)
    j.espelhar(a, b, c)

    # botas: bico fino e um cristal em cada calcanhar
    a = j.peca('greva', 'right_leg', B, fase=.6); a.caixa(-3, 2, 7.5, 11.5, -3, 3, chapa, so('ftd', fp)); a.caixa(-1.5, .5, 5.5, 11, -3.5, -3, prata, so('f', veio(MANA, 1)))
    b = j.peca('pe', 'right_leg', B); b.caixa(-3, 2, 11, 12.5, -3.5, 3, escura, so('ftd', fpB)); b.caixa(-2, 1, 11, 12.5, -5.5, -3.5, chapa, so('fc', fp)); b.caixa(-1, 0, 10.5, 12, -7, -5.5, prata)
    c = j.peca('calcanhar', 'right_leg', B, o=(-2.5, 10, 2), g=(-46, 0, -22), fase=.8, mov='brilho', roda=45); bico(c, 1, -6, 1.5, pedra)
    j.espelhar(a, b, c)
    # máscara do elmo: o rosto inteiro em cristal lapidado, em quilha, com moldura de prata e os olhos acesos. Fica por último para não mudar a pintura do resto
    vidro, vidro2, fundo = lapidado(ROXO, 1.3), lapidado(ROXO, 1.3, True), lapidado(NOITE, -1.2); deita = lambda z: graus(vezes(giro(0, 15, 0), giro(0, 0, z)))   # deita: gira a peça sem sair do plano da máscara
    a = j.peca('mascara', 'head', E, o=(0, -3, -5.9), g=(0, 15, 0))
    a.caixa(-4.5, 0, -3.5, 3, .5, 1.5, fundo); a.caixa(-4, 0, -3.5, -1.5, -.5, 1, vidro2)                      # fundo e testa
    a.caixa(-4, 0, .5, 3, -.5, 1, vidro); a.caixa(-3, 0, 3, 4, -.5, 1, vidro2); a.caixa(-1.5, 0, 4, 5, -.5, 1, vidro)   # do osso do rosto ao queixo
    b = j.peca('moldura', 'head', E, o=(0, -3, -5.9), g=(0, 15, 0)); b.caixa(-5, -4, -3.5, 2.5, -1, 1.5, prata)
    c = j.peca('queixo', 'head', E, o=(-4.3, -.9, -4.8), g=deita(-54)); c.caixa(-.5, .5, 0, 5.5, -1, 1, prata)
    d = j.peca('faceta', 'head', E, o=(-2.3, -1.4, -5.5), g=deita(45)); d.caixa(-1, 1, -1, 1, -.5, .5, lapidado(ROXO, 2.4, True))
    e = j.peca('olho', 'head', E, o=(-2.3, -3.6, -5.2), g=deita(14)); e.caixa(-1.5, 1.5, -.5, .5, -.5, .5, aceso(MANA))
    j.espelhar(a, b, c, d, e)
    p = j.peca('nariz', 'head', E, o=(0, -3, -6)); p.caixa(-.5, .5, -1.5, 5, -1, .5, prata)
    return j


def soberanio():
    """Realeza e luz: marfim e ouro, coroa no elmo, asa no ombro, sol no peito e o halo aceso."""
    j = Jogo('soberanio'); chapa, ouro = metal(MARFIM, 1.1, .04), metal(OURO, .3, .05); joia = cristal(VIOLETA, ALMA); manto = pano(VIOLETA, 6); luz = aceso(SOL)
    fo, foB, foP = friso(OURO), friso(OURO, 'b'), friso(OURO, 'lrb'); filete = so('ftde', sulco(MARFIM, 2))
    # elmo com a coroa
    p = j.peca('casco', 'head', E); p.caixa(-4.5, 4.5, -9, -6, -4.5, 4.5, chapa); p.caixa(-3.5, 3.5, -9.5, -9, -3.5, 3.5, chapa); p.caixa(-4.5, 4.5, -6, .5, 3.5, 5, chapa, so('t', fo)); p.caixa(-5, -4, -6, -.5, -1, 4, chapa, so('d', fo)); p.caixa(4, 5, -6, -.5, -1, 4, chapa, so('e', fo))
    p = j.peca('coroa', 'head', E, fase=.1); p.caixa(-5, 5, -8.5, -6.5, -5.5, -4.5, ouro, so('f', traco(ALMA, ['#....#....#'], False))); p.caixa(-5, 5, -8.5, -6.5, 4.5, 5.5, ouro); p.caixa(-5.5, -4.5, -8.5, -6.5, -5.5, 5.5, ouro); p.caixa(4.5, 5.5, -8.5, -6.5, -5.5, 5.5, ouro)
    p.caixa(-1, 1, -13, -8.5, -5.5, -4.5, ouro); p.caixa(-.5, .5, -14.5, -13, -5.5, -4.5, luz); p.caixa(-1.5, 1.5, -11, -8.5, -5.5, -4.5, ouro, so('f', friso(OURO)))
    for x in (-5.5, 4.5):
        for z, h in ((-5.5, 2.5), (-.5, 1.5), (4.5, 2)): p.caixa(x, x + 1, -8.5 - h, -8.5, z, z + 1, ouro); p.caixa(x, x + 1, -9 - h, -8.5 - h, z, z + 1, luz)
    for x in (-3.5, 2.5): p.caixa(x, x + 1, -10, -8.5, -5.5, -4.5, ouro); p.caixa(x, x + 1, -10, -8.5, 4.5, 5.5, ouro)
    p.caixa(-.5, .5, -11.5, -8.5, 4.5, 5.5, ouro)
    p = j.peca('joia', 'head', E, o=(0, -8.5, -6), g=(0, 0, 45), fase=0); p.caixa(-1, 1, -1, 1, -.5, .5, joia)
    a = j.peca('face', 'head', E, o=(-4.5, -4, -2), g=(0, 12, 0)); a.caixa(-.5, .5, -2, 3.5, -3, 1, chapa, so('d', fo)); a.caixa(-.5, .5, 3.5, 4.5, -3, -1, ouro)
    j.espelhar(a)
    # halo: anel de doze lados, com raios
    for k in range(12):
        h = j.peca('halo%02d' % k, 'head', E, o=(0, -5.5, 7.5), g=(0, 0, 30 * k), mov='halo', i=k, fase=k / 12); h.caixa(-2, 2, -8, -7, -.5, .5, luz)
        if k % 3 == 0: h.caixa(-.5, .5, -11, -9, -.5, .5, ouro); h.caixa(-1, 1, -9.5, -8, -.5, .5, ouro); h.caixa(-.5, .5, -12, -11, -.5, .5, luz)
        else: h.caixa(-.5, .5, -9, -8, -.5, .5, ouro)

    # peitoral: o sol no peito, gola de ouro e o manto curto
    p = j.peca('couraca', 'body', P); p.caixa(-4.5, 4.5, -.5, 7.5, -2.5, 2.5, chapa, so('t', fo)); p.caixa(-4.5, 4.5, 7, 9, -3, 3, chapa, so('ftde', foB)); p.caixa(-4, 4, 8.5, 10.5, -2.5, 2.5, ouro)
    a = j.peca('peito', 'body', P, o=(0, 0, -3.5), g=(0, -14, 0)); a.caixa(-5, 0, .5, 6, 0, 1.5, chapa, so('f', fo)); a.caixa(-4, 0, 6, 7.5, .5, 1.5, chapa, so('f', foB))
    j.espelhar(a)
    for k in range(8):
        r = j.peca('raio%d' % k, 'body', P, o=(0, 3.5, -4), g=(0, 0, 45 * k), fase=.05 + .02 * k); r.caixa(-.5, .5, -4.5 if k % 2 == 0 else -3.5, -1, -.5, .5, ouro if k % 2 else luz)
    p = j.peca('sol', 'body', P, o=(0, 3.5, -4), g=(0, 0, 45)); p.caixa(-1.5, 1.5, -1.5, 1.5, -1, .5, ouro, so('f', fo)); p.caixa(-1, 1, -1, 1, -1.5, -1, joia)
    p = j.peca('gola', 'body', P); p.caixa(-4, 4, -1, .5, -4.5, -2.5, ouro, so('f', fo)); p.caixa(-5, -3.5, -2, .5, -3.5, 3.5, ouro); p.caixa(3.5, 5, -2, .5, -3.5, 3.5, ouro); p.caixa(-4.5, 4.5, -3, .5, 2.5, 4, ouro, so('t', fo))
    estrela = traco(SOL, ['....#....', '....#....', '..+.#.+..', '...+#+...', '#########', '...+#+...', '..+.#.+..', '....#....', '....#....'], False)
    q = j.peca('manto', 'body', P, o=(0, 0, 4), g=(6, 0, 0), mov='manto', fase=.4); q.caixa(-5.5, 5.5, 0, 7, 0, .5, manto, so('ft', friso(OURO, 'lr')), so('t', estrela))
    r = j.peca('manto2', 'body', P, o=(0, 7, 0), g=(4, 0, 0), mov='manto', i=1, fase=.6, mae=q); r.caixa(-5.5, 5.5, 0, 6, 0, .5, manto, so('ft', friso(OURO, 'lrb', 2)), so('ft', ponta(3)))
    a = j.peca('ombreira', 'right_arm', P, o=(-.5, -1.5, 0), g=(0, 0, 10)); a.caixa(-4.5, 2, -2.5, 0, -3.5, 3.5, chapa, so('cftd', fo)); a.caixa(-4, 1.5, 0, 2, -3, 3, chapa, so('ftd', foB)); a.caixa(-2.5, .5, -3.5, -2.5, -2, 2, ouro)
    asas = [a]
    for k, (g, t, y) in enumerate(((64, 11, -2.5), (44, 10.5, -2), (24, 9, -1), (4, 7, .5))):    # penas largas, uma por cima da outra
        w = j.peca('asa%d' % k, 'right_arm', P, o=(-2.5, y, 2.5 - .75 * k), g=(0, -14, g), mov='asa', i=k, fase=.3 + .12 * k)
        w.caixa(-t + 1.5, 0, -1.5, 1.5, -.5, .5, chapa, so('ft', friso(OURO, 'b'))); w.caixa(-t, -t + 1.5, -1, 1.5, -.5, .5, chapa, so('ft', friso(OURO, 'lb'))); w.caixa(-t - 1, -t, 0, 1.5, -.5, .5, ouro); w.caixa(-t + 2, -1.5, -.5, 0, -1, 1, luz); asas.append(w)
    e = j.peca('manopla', 'right_arm', P, fase=.5); e.caixa(-3.5, 1.5, 4.5, 9.5, -2.5, 2.5, chapa, so('ftd', fo)); e.caixa(-3.5, 1.5, 2, 4.5, -2.5, 2.5, manto); e.caixa(-4, 1.5, 4, 5.5, -3, 3, ouro); e.caixa(-3.5, 1.5, 9.5, 10.5, -2.5, 2.5, ouro)
    f = j.peca('barbatana', 'right_arm', P, o=(-3.5, 9, 0), g=(0, 0, -14), fase=.6); f.caixa(-1, 0, -5.5, 0, -1.5, 1.5, chapa, so('d', fo)); f.caixa(-1, 0, -7, -5.5, -.5, .5, ouro); f.caixa(-1.5, -1, -4.5, -1.5, -.5, .5, joia)
    j.espelhar(*asas, e, f)

    # calça
    p = j.peca('cinto', 'body', C, fase=.3); p.caixa(-4.5, 4.5, 10, 12, -2.5, 2.5, ouro, so('ftde', friso(OURO, 'tb'))); p.caixa(-1.5, 1.5, 9.5, 12.5, -3.5, -2.5, chapa, so('f', fo), so('f', traco(ALMA, ['#+', '+#'], False)))
    p = j.peca('frente', 'body', C, o=(0, 12, -3), g=(-4, 0, 0), mov='frente', fase=.5); p.caixa(-2, 2, 0, 8.5, -.5, 0, manto, so('ft', foP), so('f', traco(SOL, ['..#..', '.+#+.', '#####', '.+#+.', '..#..'], False)), so('ft', ponta(2)))
    a = j.peca('coxa', 'right_leg', C); a.caixa(-2.5, 2, 0, 7.5, -2.5, 2.5, chapa, so('ftd', sulco(MARFIM, 2)))
    b = j.peca('saia', 'right_leg', C, o=(-1.5, -.5, -2.5), g=(-10, 0, 4), mov='saia'); b.caixa(-1.5, 2, 0, 5.5, -1, .5, chapa, so('f', fo)); b.caixa(-1, 1.5, 5.5, 7, -.5, .5, ouro)
    c = j.peca('saia_lado', 'right_leg', C, o=(-2.5, -.5, 0), g=(0, 0, 12), mov='saia', i=1, fase=.4); c.caixa(-1, .5, 0, 6.5, -3, 3, chapa, so('d', fo), so('d', veio(SOL, 3))); c.caixa(-1, .5, 6.5, 8, -1.5, 1.5, ouro)
    d = j.peca('saia_tras', 'right_leg', C, o=(0, -.5, 2.5), g=(10, 0, 0), mov='saia', i=2); d.caixa(-3, 1.5, 0, 6, -.5, 1, chapa, so('t', fo)); d.caixa(-2, .5, 6, 7.5, -.5, .5, ouro)
    e = j.peca('joelho', 'right_leg', C, o=(0, 6.5, -3), g=(0, 0, 45), fase=.6); e.caixa(-1.5, 1.5, -1.5, 1.5, -1, .5, ouro, so('f', fo)); e.caixa(-1, 1, -1, 1, -1.5, -1, joia)
    j.espelhar(a, b, c, d, e)

    # botas aladas
    a = j.peca('greva', 'right_leg', B, fase=.7); a.caixa(-3, 2, 7.5, 11.5, -3, 3, chapa, so('ftd', fo)); a.caixa(-3.5, 2, 6.5, 8, -3.5, 3.5, ouro); a.caixa(-1.5, .5, 7.5, 11, -4, -3, ouro, so('f', veio(SOL, 1)))
    b = j.peca('pe', 'right_leg', B); b.caixa(-3, 2, 11, 12.5, -3.5, 3.5, ouro); b.caixa(-2.5, 1.5, 10.5, 12.5, -5, -3.5, chapa, so('fc', fo)); b.caixa(-1.5, .5, 11, 12.5, -6, -5, ouro)
    asa = [a, b]
    for k, (g, t) in enumerate(((52, 6), (26, 5), (2, 4))):
        w = j.peca('asa_pe%d' % k, 'right_leg', B, o=(-3, 9.5 + .5 * k, 1), g=(0, 52, g), mov='asa', i=k, fase=.8); w.caixa(-t, 0, -1, 1, -.5, .5, chapa, so('ft', friso(OURO, 'b'))); w.caixa(-t - 1, -t, 0, 1, -.5, .5, ouro); asa.append(w)
    j.espelhar(*asa)
    return j


METAIS = dict(stiflerita=stiflerita, velarita=velarita, soberanio=soberanio)
def pele():
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); t = np.array(im)
    def r(x, y, w, h, c): t[y:y + h, x:x + w] = (*c, 255)
    r(0, 0, 32, 16, (196, 146, 112)); r(8, 0, 8, 8, (70, 44, 32)); r(0, 8, 32, 2, (70, 44, 32)); r(24, 8, 8, 6, (70, 44, 32)); r(9, 12, 2, 1, (250, 250, 250)); r(13, 12, 2, 1, (250, 250, 250)); r(10, 12, 1, 1, (60, 90, 150)); r(13, 12, 1, 1, (60, 90, 150)); r(11, 14, 2, 1, (150, 96, 80))
    r(16, 16, 24, 16, (72, 78, 92)); r(40, 16, 16, 16, (72, 78, 92)); r(40, 28, 16, 4, (196, 146, 112)); r(32, 48, 16, 16, (72, 78, 92)); r(32, 60, 16, 4, (196, 146, 112)); r(0, 16, 16, 16, (48, 46, 58)); r(16, 48, 16, 16, (48, 46, 58)); return t


POSE = dict(right_arm=(6, 0, 7), left_arm=(-10, 0, -7), right_leg=(-8, 0, 1), left_leg=(8, 0, -1))
def icone(j, vaga, lado=32, f=8):
    """O próprio modelo, visto de três quartos e reduzido, com contorno escuro."""
    q = Jogo(j.nome); q.tex, q.luz, q.pecas = j.tex, j.luz, [p for p in j.pecas if p.vaga == vaga and p.mov not in ('halo', 'orbita', 'cauda')]
    v = Vista(900, 900, 24, -30, 14, dict(elmo=(0, -5, 0), peitoral=(0, 4, 0), calca=(0, 13, 0), botas=(0, 20, 0))[vaga]); v.jogo(q, {}); im = v.imagem(); im = im.crop(im.getbbox()); n = (lado - 2) * f; e = n / max(im.size)
    im = im.resize((max(1, round(im.width * e)), max(1, round(im.height * e))), Image.NEAREST); tela = Image.new('RGBA', (lado * f, lado * f)); tela.paste(im, ((lado * f - im.width) // 2, (lado * f - im.height) // 2))
    a = np.array(tela, float).reshape(lado, f, lado, f, 4); peso = a[..., 3:] / 255; cor = (a[..., :3] * peso).sum((1, 3)) / np.maximum(1, peso.sum((1, 3))); cheio = peso.mean((1, 3))[..., 0] > .45
    cor = np.clip((cor - 110) * 1.15 + 124, 0, 255); s = np.zeros((lado, lado, 4), np.uint8); s[cheio, :3] = cor[cheio]; s[cheio, 3] = 255; borda = np.zeros_like(cheio)
    for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)): borda |= np.roll(cheio, (dy, dx), (0, 1))
    borda &= ~cheio; s[borda] = (*[int(c * .28) for c in cor[cheio].mean(0)], 255); return Image.fromarray(s)


def escrever(jogos):
    """Só escreve o que mudou, para não sujar o histórico."""
    def grava(caminho, dados):
        c = os.path.join(RAIZ, caminho); os.makedirs(os.path.dirname(c), exist_ok=True)
        if not os.path.exists(c) or open(c, 'rb').read() != dados: open(c, 'wb').write(dados)
    def png(im): import io; b = io.BytesIO(); im.save(b, 'PNG', optimize=True); return b.getvalue()
    for n, j in jogos.items():
        partes = []
        for p in j.pecas:
            q = dict(name=p.nome, limb=p.membro, slot=p.vaga, pivot=[round(v, 3) for v in p.o], rotation=[round(v, 3) for v in p.g])
            if p.mae is not None: q['parent'] = p.mae.nome
            if p.mov: q.update(move=p.mov, index=p.i)
            if p.fase: q['phase'] = round(p.fase, 3)
            q['boxes'] = [dict(uv=list(c['uv']), **{'from': list(c['de'])}, size=list(c['t']), grow=round(c['folga'], 2), **({'mirror': True} if c['vira'] else {}), **({'glow': True} if c['luz'] else {})) for c in p.caixas]; partes.append(q)
        assert len({(p.membro, p.nome) for p in j.pecas}) == len(j.pecas)
        grava(f'soberania_bridge/models/armor/{n}.json', ('{"texture": [%d, %d], "parts": [\n' % (j.L, 2 * j.A) + ',\n'.join(json.dumps(p) for p in partes) + '\n]}\n').encode()); grava(f'soberania_bridge/textures/models/armor/{n}.png', png(j.imagem()))
        for v in (E, P, C, B): grava(f'soberania/textures/item/{v}_de_{n}.png', png(icone(j, v)))


def folha(jogos, saida):
    """Para mostrar: cada metal de frente, três quartos, lado, costas e no escuro, e embaixo as peças sozinhas e os ícones."""
    pl = pele(); L, A, e = 520, 640, 15; F = Image.new('RGBA', (L * 5, (A + 330) * 3), (52, 50, 62, 255))
    for m, (n, j) in enumerate(jogos.items()):
        y = m * (A + 330)
        for k, (yaw, escuro) in enumerate(((0, 0), (-35, 0), (-90, 0), (150, 0), (-35, 1))):
            v = Vista(L, A, e, yaw, 10, (0, 4.5, 0), escuro); v.corpo(pl, POSE); v.jogo(j, POSE); im = v.imagem()
            if escuro: F.paste((12, 11, 18, 255), (L * k, y, L * k + L, y + A))
            F.paste(im, (L * k, y), im)
        for k, q in enumerate((E, P, C, B)):
            v = Vista(430, 310, 13, -35, 10, dict(elmo=(0, -5.5, 0), peitoral=(0, 3, 0), calca=(0, 13, 0), botas=(0, 19, 0))[q]); v.corpo(pl); v.jogo(j, None, (q,)); im = v.imagem(); F.paste(im, (430 * k, y + A + 10), im)
            im = icone(j, q).resize((192, 192), Image.NEAREST); F.paste(im, (1740 + 210 * k, y + A + 70), im)
    F.save(saida)


if __name__ == '__main__':
    jogos = {n: f() for n, f in METAIS.items()}
    for n, j in jogos.items(): print(n, len(j.pecas), 'peças,', sum(len(p.caixas) for p in j.pecas), 'caixas, textura até', j.prat[1] + j.prat[2])
    escrever(jogos)
    if len(sys.argv) > 1: folha(jogos, sys.argv[1])
