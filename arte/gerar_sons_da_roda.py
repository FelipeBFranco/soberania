"""Sons da roda do dharma, feitos do zero por síntese: o estalo de cada giro e o gongo da adaptação completa.

Só a biblioteca padrão para o som; a gravação em .ogg usa a libvorbisenc que houver no computador.
Uso: python -I arte/gerar_sons_da_roda.py <pasta com libogg, libvorbis e libvorbisenc> [pasta para cópias .wav]
"""
import ctypes, glob, math, os, random, struct, sys, wave

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
DESTINO = os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania_bridge/sounds/roda')
TAXA = 44100


def silencio(segundos): return [0.0] * int(TAXA * segundos)


def modos(saida, inicio, parciais, volume=1.0, ataque=0.001):
    """Soma um corpo de metal batido: cada parcial é (frequência, força, segundos até sumir)."""
    zero = int(inicio * TAXA)
    for freq, forca, dura in parciais:
        fase, passo = random.random() * math.tau, math.tau * freq / TAXA
        queda, env = math.exp(-6.9 / (dura * TAXA)), volume * forca
        for i in range(min(len(saida) - zero, int(dura * TAXA))):
            saida[zero + i] += env * min(1, i / (ataque * TAXA)) * math.sin(fase + passo * i)
            env *= queda


def ruido(saida, inicio, dura, volume, corte):
    """Um sopro de ruído abafado: o choque seco antes do metal cantar."""
    zero, y, a = int(inicio * TAXA), 0.0, 1 - math.exp(-math.tau * corte / TAXA)
    for i in range(int(dura * TAXA)):
        if zero + i >= len(saida): break
        y += a * (random.uniform(-1, 1) - y)
        saida[zero + i] += y * volume * math.exp(-6.9 * i / (dura * TAXA))


def fechar(som, pico):
    teto = max(abs(x) for x in som)
    som = [math.tanh(1.3 * x / teto) for x in som]
    teto = max(abs(x) for x in som)
    fim = int(.03 * TAXA)
    return [x / teto * pico * min(1, (len(som) - i) / fim) for i, x in enumerate(som)]


def eco(som, volume, tamanho=1.0, queda=.8):
    """Um salão de pedra em volta: ecos cada vez mais abafados (quatro filtros pente em paralelo)."""
    soma = [0.0] * len(som)
    for atraso in (.0437, .0531, .0613, .0719):
        n = int(atraso * tamanho * TAXA); linha, y = [0.0] * n, 0.0
        for i, x in enumerate(som):
            volta = linha[i % n]
            y += .22 * (volta - y)
            linha[i % n] = x + y * queda
            soma[i] += volta
    return [x + volume * .25 * s for x, s in zip(som, soma)]


def pancada(saida, inicio, de, ate, dura, volume):
    """O peso: um grave que desce enquanto some."""
    zero, fase = int(inicio * TAXA), 0.0
    for i in range(int(dura * TAXA)):
        if zero + i >= len(saida): break
        x = i / (dura * TAXA)
        fase += math.tau * (ate + (de - ate) * math.exp(-9 * x)) / TAXA
        saida[zero + i] += volume * min(1, i / 90) * math.exp(-5 * x) * math.sin(fase)


def faixa(saida, inicio, dura, de, ate, volume, forma):
    """Ruído só entre duas frequências, com o volume desenhado por forma(0 a 1): a massa rangendo."""
    zero, a1, a2 = int(inicio * TAXA), 1 - math.exp(-math.tau * ate / TAXA), 1 - math.exp(-math.tau * de / TAXA)
    x1 = x2 = g1 = g2 = 0.0
    total = min(int(dura * TAXA), len(saida) - zero)
    bruto = []
    for _ in range(total):
        x1 += a1 * (random.uniform(-1, 1) - x1); x2 += a1 * (x1 - x2)
        g1 += a2 * (x2 - g1); g2 += a2 * (x2 - g1 - g2)
        bruto.append(x2 - g1 - g2)
    forca = math.sqrt(sum(x * x for x in bruto) / total)
    for i, x in enumerate(bruto): saida[zero + i] += volume * x / forca * forma(i / total)


def giro(n):
    """A roda gira um passo: uma massa enorme de metal que arranca de uma vez, ronca, range e vai parando no eco."""
    random.seed(80 + n)
    som, tom = silencio(2.2), 1 + (n - 2) * .025
    corpo = lambda x: min(1, x / .035) * (1 if x < .3 else math.exp(-3.4 * (x - .3)))
    pancada(som, .02, 130, 41 * tom, 1.0, 1.1)
    faixa(som, 0, 2.1, 26, 62, .62, corpo)                                   # o ronco que se sente no peito
    faixa(som, 0, 2.0, 130, 620, .24, corpo)                                 # o arrasto do metal
    faixa(som, .02, .55, 900, 1700, .10, lambda x: math.sin(math.pi * x) ** .7)   # o rangido, curto
    modos(som, .02, [(67 * tom, .5, 1.9), (113 * tom, .4, 1.8), (149 * tom, .34, 1.7), (187 * tom, .3, 1.6), (283 * tom, .24, 1.4),
                     (353 * tom, .2, 1.2), (467 * tom, .15, 1.0), (631 * tom, .1, .8)], .8, .012)
    modos(som, .1, [(1087 * tom, .1, .7), (1171 * tom, .09, .7), (1289 * tom, .08, .6), (1433 * tom, .06, .5)], .8, .05)
    return fechar(eco(som, .45, 1.2), .95)


def completa():
    """Dez batidas, uma por raio, e o gongo grave quando a roda trava. O tempo é o de WheelSpin.STRONG_TURN: 31 tiques."""
    random.seed(8)
    som, trava = silencio(4.4), 31 / 20
    for k in range(1, 10):
        t, v = trava * k / 10, .35 + .04 * k
        pancada(som, t, 140, 52, .3, v)
        modos(som, t, [(113, .5, .35), (187, .4, .3), (283, .25, .25), (467, .12, .18)], v, .003)
    faixa(som, 0, trava, 28, 70, .3, lambda x: x)
    pancada(som, trava, 170, 46, .9, 1.4)
    ruido(som, trava, .12, 1.4, 900)
    modos(som, trava, [(58, 1.0, 1.5), (87.3, 1.0, 2.8), (88.1, .8, 2.8), (131, .55, 2.7), (173.5, .6, 2.6), (174.9, .45, 2.6), (233, .4, 2.3),
                       (311, .3, 2.0), (397, .25, 1.7), (521, .18, 1.4), (642, .12, 1.2)], .9, .004)
    return fechar(eco(som, .45, 1.3), .95)


class Vorbis:
    """O mínimo da API de codificação. As estruturas opacas recebem espaço de sobra."""
    class Pagina(ctypes.Structure):
        _fields_ = [('h', ctypes.POINTER(ctypes.c_ubyte)), ('hl', ctypes.c_long), ('b', ctypes.POINTER(ctypes.c_ubyte)), ('bl', ctypes.c_long)]

    def __init__(self, pasta):
        abrir = lambda nome: ctypes.CDLL(sorted(glob.glob(os.path.join(pasta, nome)))[0], ctypes.RTLD_GLOBAL)
        self.ogg, self.vorbis, self.enc = abrir('libogg*.dylib'), abrir('libvorbis.*dylib'), abrir('libvorbisenc*.dylib')
        self.vorbis.vorbis_analysis_buffer.restype = ctypes.POINTER(ctypes.POINTER(ctypes.c_float))

    def gravar(self, caminho, som, qualidade=.5):
        novo = lambda: ctypes.create_string_buffer(4096)
        info, nota, estado, bloco, fluxo, pagina = novo(), novo(), novo(), novo(), novo(), self.Pagina()
        pac = [novo() for _ in range(3)]
        v, o = self.vorbis, self.ogg
        v.vorbis_info_init(info)
        if self.enc.vorbis_encode_init_vbr(info, ctypes.c_long(1), ctypes.c_long(TAXA), ctypes.c_float(qualidade)): raise SystemExit('o codificador recusou')
        v.vorbis_comment_init(nota); v.vorbis_analysis_init(estado, info); v.vorbis_block_init(estado, bloco); o.ogg_stream_init(fluxo, 8)
        v.vorbis_analysis_headerout(estado, nota, *pac)
        for p in pac: o.ogg_stream_packetin(fluxo, p)
        with open(caminho, 'wb') as arq:
            def escrever(funcao):
                while funcao(fluxo, ctypes.byref(pagina)):
                    arq.write(ctypes.string_at(pagina.h, pagina.hl) + ctypes.string_at(pagina.b, pagina.bl))
            escrever(o.ogg_stream_flush)
            for i in range(0, len(som) + 1024, 1024):
                parte = som[i:i + 1024]
                if parte: ctypes.memmove(v.vorbis_analysis_buffer(estado, 1024)[0], struct.pack(f'{len(parte)}f', *parte), 4 * len(parte))
                v.vorbis_analysis_wrote(estado, len(parte))
                while v.vorbis_analysis_blockout(estado, bloco) == 1:
                    v.vorbis_analysis(bloco, None); v.vorbis_bitrate_addblock(bloco)
                    while v.vorbis_bitrate_flushpacket(estado, pac[0]):
                        o.ogg_stream_packetin(fluxo, pac[0]); escrever(o.ogg_stream_pageout)
                if not parte: break
            escrever(o.ogg_stream_flush)


if __name__ == '__main__':
    if len(sys.argv) < 2: raise SystemExit(__doc__)
    os.makedirs(DESTINO, exist_ok=True)
    gravador = Vorbis(sys.argv[1])
    for nome, som in (('giro1', giro(1)), ('giro2', giro(2)), ('giro3', giro(3)), ('completa', completa())):
        gravador.gravar(os.path.join(DESTINO, nome + '.ogg'), som)
        print(nome, round(len(som) / TAXA, 2), 's', os.path.getsize(os.path.join(DESTINO, nome + '.ogg')), 'bytes')
        if len(sys.argv) > 2:
            with wave.open(os.path.join(sys.argv[2], nome + '.wav'), 'wb') as w:
                w.setnchannels(1); w.setsampwidth(2); w.setframerate(TAXA)
                w.writeframes(b''.join(struct.pack('<h', int(x * 32767)) for x in som))
