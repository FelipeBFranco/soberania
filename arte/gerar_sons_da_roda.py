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


def arrasto(saida, inicio, dura, volume):
    """A massa se movendo antes de travar: um ronco que cresce."""
    zero, y, z = int(inicio * TAXA), 0.0, 0.0
    for i in range(int(dura * TAXA)):
        x = i / (dura * TAXA)
        y += .03 * (random.uniform(-1, 1) - y); z += .03 * (y - z)
        saida[zero + i] += volume * 9 * z * x * x * (1 - x ** 12)


def giro(n, versao='bronze'):
    """A roda gira um passo: a massa se arrasta e trava com uma pancada só, grave, que ecoa."""
    random.seed(80 + n)
    som, tom, t = silencio(2.6), 1 + (n - 2) * .02, .16
    arrasto(som, 0, t + .02, .8)
    if versao == 'bronze':   # sino de templo, grave e longo
        pancada(som, t, 150, 62, .55, 1.3)
        ruido(som, t, .05, .8, 700)
        modos(som, t, [(98 * tom, .9, 2.0), (147.5 * tom, .8, 2.2), (148.6 * tom, .5, 2.2), (196 * tom, .7, 1.8), (247 * tom, .5, 1.5),
                       (294 * tom, .42, 1.2), (392 * tom, .3, .9), (523 * tom, .18, .6), (698 * tom, .09, .35)], .75, .003)
    else:                    # porta de cofre: pedra e ferro, seco e pesado
        pancada(som, t, 190, 48, .7, 1.8)
        ruido(som, t, .16, 2.2, 420)
        modos(som, t, [(73 * tom, 1.0, .9), (118 * tom, .9, .8), (171 * tom, .7, .7), (229 * tom, .55, .6), (318 * tom, .4, .45),
                       (437 * tom, .22, .3)], .8, .002)
    return fechar(eco(som, .5 if versao == 'bronze' else .8), .92)


def completa():
    """Gongo grave: a pancada, o corpo que bate em par e os agudos que florescem depois."""
    random.seed(8)
    som = silencio(4.6)
    ruido(som, 0, .12, 1.4, 900)
    modos(som, 0, [(58, 1.0, 1.6), (87.3, 1.0, 4.4), (88.1, .8, 4.4), (131, .55, 3.8), (173.5, .6, 3.5), (174.9, .45, 3.5), (233, .4, 2.9),
                   (311, .3, 2.4), (397, .25, 2.0), (521, .18, 1.6)], .8, .004)
    modos(som, 0, [(642, .16, 2.2), (811, .14, 2.0), (1033, .06, 1.3)], .9, .22)
    pancada(som, 0, 170, 46, .9, 1.4)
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
