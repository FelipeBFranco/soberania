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


def giro(n):
    """Catraca pesada: dois dentes que passam arranhando e a trava que cai no lugar."""
    random.seed(80 + n)
    som, tom = silencio(.95), 1 + (n - 1) * .045
    for t, v in ((0, .3), (.085, .42)):
        ruido(som, t, .03, v * 1.5, 3800)
        modos(som, t, [(740 * tom, .5, .07), (1510 * tom, .4, .05), (2630 * tom, .25, .04)], v)
    t = .2
    ruido(som, t, .06, 1.7, 2200)
    modos(som, t, [(96 * tom, 1.0, .22), (187 * tom, .7, .3), (418 * tom, .5, .5), (683 * tom, .42, .6), (1127 * tom, .3, .5),
                   (1864 * tom, .2, .35), (2911 * tom, .1, .22)], .9)
    return fechar(som, .8)


def completa():
    """Gongo grave: a pancada, o corpo que bate em par e os agudos que florescem depois."""
    random.seed(8)
    som = silencio(4.6)
    ruido(som, 0, .12, 1.4, 900)
    modos(som, 0, [(58, 1.0, 1.6), (87.3, 1.0, 4.4), (88.1, .8, 4.4), (131, .55, 3.8), (173.5, .6, 3.5), (174.9, .45, 3.5), (233, .4, 2.9),
                   (311, .3, 2.4), (397, .25, 2.0), (521, .18, 1.6)], .8, .004)
    modos(som, 0, [(642, .16, 2.2), (811, .14, 2.0), (1033, .11, 1.7), (1379, .08, 1.4), (1811, .05, 1.1)], .9, .22)
    modos(som, 0, [(1240, .22, .12), (2210, .16, .08)], .8)
    return fechar(som, .92)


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
