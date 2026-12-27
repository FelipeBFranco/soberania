import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.IntStream;
import java.util.zip.*;
import javax.imageio.ImageIO;

/**
 * Desenha um capital.schem com os modelos e as texturas dos jars, sem abrir o jogo: traçado de raios, sol com sombra, luz de bloco e noite.
 * Uso: java Vistas.java capital.schem pasta_de_saida cenas.txt [--mods pasta] [--cliente 1.21.1.jar] [--so nome,nome] [--skins pasta] [--rei skin.png] [--tique n]
 * --rei: a skin 64x64 de quem faz o imperador, já que no jogo ela é buscada na hora; sem ela vale o rei.png da pasta. --tique: o momento da animação da arma dele. No lugar do capital.schem, a palavra arma desenha só a arma do imperador, de perfil.
 * Cada linha de cenas.txt: nome tipo parâmetros. Tipos e parâmetros em LEIA.md.
 */
public class Vistas {
    // ---------- NBT ----------
    static Object tag(DataInputStream in, int t) throws IOException {
        switch (t) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: { byte[] b = new byte[in.readInt()]; in.readFully(b); return b; }
            case 8: return in.readUTF();
            case 9: { int e = in.readByte(), n = in.readInt(); List<Object> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(tag(in, e)); return l; }
            case 10: { Map<String, Object> m = new LinkedHashMap<>(); for (int e; (e = in.readByte()) != 0; ) { String k = in.readUTF(); m.put(k, tag(in, e)); } return m; }
            case 11: { int[] a = new int[in.readInt()]; for (int i = 0; i < a.length; i++) a[i] = in.readInt(); return a; }
            default: { long[] a = new long[in.readInt()]; for (int i = 0; i < a.length; i++) a[i] = in.readLong(); return a; }
        }
    }

    // ---------- JSON ----------
    static final class Json {
        final String s; int p;
        Json(String s) { this.s = s; }
        static Object ler(String s) { return new Json(s).valor(); }
        void pula() {
            while (p < s.length()) {
                char c = s.charAt(p);
                if (c <= ' ' || c == '\uFEFF') p++;
                else if (c == '/' && s.charAt(p + 1) == '/') while (p < s.length() && s.charAt(p) != '\n') p++;
                else break;
            }
        }
        Object valor() {
            pula(); char c = s.charAt(p);
            if (c == '{') {
                p++; Map<String, Object> m = new LinkedHashMap<>();
                while (true) { pula(); if (s.charAt(p) == '}') { p++; return m; } if (s.charAt(p) == ',') { p++; continue; } String k = (String) valor(); pula(); p++; m.put(k, valor()); }
            }
            if (c == '[') { p++; List<Object> l = new ArrayList<>(); while (true) { pula(); if (s.charAt(p) == ']') { p++; return l; } if (s.charAt(p) == ',') { p++; continue; } l.add(valor()); } }
            if (c == '"') {
                StringBuilder b = new StringBuilder(); p++;
                while ((c = s.charAt(p++)) != '"') {
                    if (c == '\\') { c = s.charAt(p++); if (c == 'u') { b.append((char) Integer.parseInt(s.substring(p, p + 4), 16)); p += 4; } else b.append(c == 'n' ? '\n' : c == 't' ? '\t' : c); }
                    else b.append(c);
                }
                return b.toString();
            }
            int q = p; while (p < s.length() && ",]} \n\r\t".indexOf(s.charAt(p)) < 0) p++;
            String t = s.substring(q, p);
            return switch (t) { case "true" -> true; case "false" -> false; case "null" -> ""; default -> Double.parseDouble(t); };
        }
    }

    // ---------- jars ----------
    static final Map<String, List<ZipFile>> JARS = new HashMap<>();
    static File cliente, mods; static final String BRIDGE = "bridge/src/main/";
    static List<ZipFile> jars(String ns) throws IOException {
        List<ZipFile> l = JARS.get(ns);
        if (l != null) return l;
        l = new ArrayList<>();
        if (ns.equals("minecraft")) l.add(new ZipFile(cliente));
        else for (File f : Objects.requireNonNull(mods.listFiles((d, n) -> n.endsWith(".jar")))) {
            ZipFile z = new ZipFile(f);
            if (z.getEntry("assets/" + ns + "/blockstates/") != null || z.getEntry("assets/" + ns + "/models/") != null || z.stream().anyMatch(e -> e.getName().startsWith("assets/" + ns + "/models/") || e.getName().startsWith("assets/" + ns + "/textures/"))) l.add(z);
            else z.close();
        }
        JARS.put(ns, l);
        return l;
    }
    static byte[] recurso(String id, String pasta, String fim) throws IOException {
        int c = id.indexOf(':'); String ns = c < 0 ? "minecraft" : id.substring(0, c), n = id.substring(c + 1);
        File nosso = new File(BRIDGE, "resources/assets/" + ns + "/" + pasta + n + fim); if (ns.startsWith("soberania") && nosso.exists()) return Files.readAllBytes(nosso.toPath());
        for (ZipFile z : jars(ns)) { ZipEntry e = z.getEntry("assets/" + ns + "/" + pasta + n + fim); if (e != null) return z.getInputStream(e).readAllBytes(); }
        return null;
    }
    static Map<String, Object> json(String id, String pasta) throws IOException {
        byte[] b = recurso(id, pasta, ".json");
        return b == null ? null : obj(Json.ler(new String(b, StandardCharsets.UTF_8)));
    }
    @SuppressWarnings("unchecked") static Map<String, Object> obj(Object o) { return (Map<String, Object>) o; }
    @SuppressWarnings("unchecked") static List<Object> lista(Object o) { return (List<Object>) o; }

    // ---------- texturas ----------
    static final class Tex { int w, h; int[] px, brilho; boolean furada, vidro; int media; }
    static final Map<String, Tex> TEX = new HashMap<>();
    static Tex textura(String id) throws IOException {
        Tex t = TEX.get(id);
        if (t != null) return t;
        t = new Tex(); byte[] b = recurso(id, "textures/", ".png");
        BufferedImage im = b == null ? null : ImageIO.read(new ByteArrayInputStream(b));
        if (im == null) { t.w = t.h = 1; t.px = new int[]{0xFFB040C0}; FALTA.add("textura " + id); }
        else {
            t.w = im.getWidth(); t.h = Math.min(im.getHeight(), im.getHeight() > im.getWidth() && im.getHeight() % im.getWidth() == 0 ? im.getWidth() : im.getHeight());
            t.px = im.getRGB(0, 0, t.w, t.h, null, 0, t.w);
            if (im.getColorModel().getColorSpace().getType() == java.awt.color.ColorSpace.TYPE_GRAY) {      // o Java clareia PNG cinza; lê o valor cru
                java.awt.image.Raster ra = im.getRaster(); int mx = (1 << im.getColorModel().getComponentSize(0)) - 1;
                for (int k = 0; k < t.px.length; k++) { int v = ra.getSample(k % t.w, k / t.w, 0) * 255 / mx, al = ra.getNumBands() > 1 ? ra.getSample(k % t.w, k / t.w, 1) * 255 / mx : t.px[k] >>> 24; t.px[k] = al << 24 | v << 16 | v << 8 | v; }
            }
        }
        long r = 0, g = 0, a = 0, n = 0;
        for (int c : t.px) { int al = c >>> 24; if (al < 26) t.furada = true; else if (al < 250) t.vidro = true; if (al > 25) { r += c >> 16 & 255; g += c >> 8 & 255; a += c & 255; n++; } }
        t.media = n == 0 ? 0 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (a / n);
        TEX.put(id, t);
        return t;
    }
    static final Set<String> FALTA = new TreeSet<>();

    // ---------- modelos ----------
    static final class Face { double[] o, u, v, n; double u0, v0, uu, uv, vu, vv, uu2, vv2; Tex t; int tinta = 0xFFFFFF; int lado; boolean acesa; }
    static final class Bloco { String nome; Map<String, String> p = new HashMap<>(); Face[] faces = {}; Face[] cubo; boolean ar, opaco, agua, pessoa; int luz; }
    record Modelo(Map<String, String> tex, List<Object> elementos) {}
    static final Map<String, Modelo> MODELOS = new HashMap<>();
    static Modelo modelo(String id) throws IOException {
        if (!id.contains(":")) id = "minecraft:" + id;
        Modelo m = MODELOS.get(id);
        if (m != null) return m;
        Map<String, String> tex = new HashMap<>(); List<Object> el = null; Map<String, Object> j = json(id, "models/");
        if (j == null) FALTA.add("modelo " + id);
        else {
            if (j.get("parent") instanceof String pai && !pai.startsWith("builtin") && !pai.contains("neoforge:")) { Modelo q = modelo(pai); tex.putAll(q.tex); el = q.elementos; }
            if (j.get("textures") != null) obj(j.get("textures")).forEach((k, v) -> tex.put(k, v instanceof String s ? s : String.valueOf(obj(v).get("sprite"))));
            if (j.get("elements") != null) el = lista(j.get("elements"));
            if (el == null && j.get("children") != null) { el = new ArrayList<>(); for (Object f : obj(j.get("children")).values()) if (obj(f).get("elements") != null) el.addAll(lista(obj(f).get("elements"))); }
        }
        m = new Modelo(tex, el); MODELOS.put(id, m);
        return m;
    }
    static double[] v3(Object o) { List<Object> l = lista(o); return new double[]{(Double) l.get(0), (Double) l.get(1), (Double) l.get(2)}; }
    static double num(Object o, double d) { return o instanceof Double x ? x : d; }
    static final String[] LADOS = {"down", "up", "north", "south", "west", "east"};
    static void montar(List<Face> saida, String id, int rx, int ry, String nome) throws IOException {
        Modelo m = modelo(id);
        if (m.elementos == null) return;
        for (Object eo : m.elementos) {
            Map<String, Object> e = obj(eo); double[] a = v3(e.get("from")), b = v3(e.get("to")); Map<String, Object> rot = e.get("rotation") == null ? null : obj(e.get("rotation"));
            if (e.get("faces") == null) continue;
            for (Map.Entry<String, Object> fe : obj(e.get("faces")).entrySet()) {
                Map<String, Object> f = obj(fe.getValue()); double x1 = a[0], y1 = a[1], z1 = a[2], x2 = b[0], y2 = b[1], z2 = b[2]; double[][] c; double[] uv; int lado = Arrays.asList(LADOS).indexOf(fe.getKey());
                switch (fe.getKey()) {
                    case "north": c = new double[][]{{x2, y2, z1}, {x1, y2, z1}, {x2, y1, z1}}; uv = new double[]{16 - x2, 16 - y2, 16 - x1, 16 - y1}; break;
                    case "south": c = new double[][]{{x1, y2, z2}, {x2, y2, z2}, {x1, y1, z2}}; uv = new double[]{x1, 16 - y2, x2, 16 - y1}; break;
                    case "west": c = new double[][]{{x1, y2, z1}, {x1, y2, z2}, {x1, y1, z1}}; uv = new double[]{z1, 16 - y2, z2, 16 - y1}; break;
                    case "east": c = new double[][]{{x2, y2, z2}, {x2, y2, z1}, {x2, y1, z2}}; uv = new double[]{16 - z2, 16 - y2, 16 - z1, 16 - y1}; break;
                    case "up": c = new double[][]{{x1, y2, z1}, {x2, y2, z1}, {x1, y2, z2}}; uv = new double[]{x1, z1, x2, z2}; break;
                    default: c = new double[][]{{x1, y1, z2}, {x2, y1, z2}, {x1, y1, z1}}; uv = new double[]{x1, 16 - z2, x2, 16 - z1};
                }
                if (f.get("uv") != null) { List<Object> l = lista(f.get("uv")); for (int i = 0; i < 4; i++) uv[i] = (Double) l.get(i); }
                double[][] q = {{uv[0], uv[1]}, {uv[2], uv[1]}, {uv[2], uv[3]}, {uv[0], uv[3]}}; int k = (int) (num(f.get("rotation"), 0) / 90);
                double[] tl = q[-k & 3], tr = q[1 - k & 3], bl = q[3 - k & 3];
                Face h = new Face(); h.u0 = tl[0] / 16; h.v0 = tl[1] / 16; h.uu = (tr[0] - tl[0]) / 16; h.uv = (tr[1] - tl[1]) / 16; h.vu = (bl[0] - tl[0]) / 16; h.vv = (bl[1] - tl[1]) / 16;
                if (rot != null) {
                    double[] o = v3(rot.get("origin")); double g = Math.toRadians(num(rot.get("angle"), 0)), s = Math.sin(g), w = Math.cos(g), z = Boolean.TRUE.equals(rot.get("rescale")) ? 1 / w : 1;
                    for (double[] v : c) {
                        double X = v[0] - o[0], Y = v[1] - o[1], Z = v[2] - o[2];
                        switch ((String) rot.get("axis")) {
                            case "x": { double t = Y * w - Z * s; Z = (Y * s + Z * w) * z; Y = t * z; break; }
                            case "y": { double t = X * w + Z * s; Z = (-X * s + Z * w) * z; X = t * z; break; }
                            default: { double t = X * w - Y * s; Y = (X * s + Y * w) * z; X = t * z; }
                        }
                        v[0] = X + o[0]; v[1] = Y + o[1]; v[2] = Z + o[2];
                    }
                }
                for (double[] v : c) {
                    for (int i = 0; i < rx / 90; i++) { double t = v[2]; v[2] = 16 - v[1]; v[1] = t; }
                    for (int i = 0; i < ry / 90; i++) { double t = 16 - v[2]; v[2] = v[0]; v[0] = t; }
                    for (int i = 0; i < 3; i++) v[i] /= 16;
                }
                h.o = c[0]; h.u = menos(c[1], c[0]); h.v = menos(c[2], c[0]); h.n = norma(cruz(h.v, h.u)); h.uu2 = ponto(h.u, h.u); h.vv2 = ponto(h.v, h.v);
                h.lado = Math.abs(h.n[1]) > .7 ? h.n[1] > 0 ? 1 : 0 : Math.abs(h.n[2]) > .7 ? h.n[2] < 0 ? 2 : 3 : h.n[0] < 0 ? 4 : 5;
                String t = (String) f.get("texture"); for (int i = 0; i < 9 && t != null && t.startsWith("#"); i++) t = m.tex.get(t.substring(1));
                h.t = textura(t == null ? "minecraft:block/missing" : t.contains(":") ? t : "minecraft:" + t);
                if (f.get("tintindex") != null && num(f.get("tintindex"), -1) >= 0) h.tinta = tinta(nome);
                h.acesa = e.get("neoforge_data") != null && num(obj(e.get("neoforge_data")).get("block_light"), 0) > 6;
                if (h.uu2 > 0 && h.vv2 > 0) saida.add(h);
            }
        }
    }
    static boolean lisa(BufferedImage o, int y, int cor) { for (int x = 0; x < o.getWidth(); x++) if (o.getRGB(x, y) != cor) return false; return true; }
    static int tinta(String n) {
        if (n.contains("spruce_leaves")) return 0x619961;
        if (n.contains("birch_leaves")) return 0x80A755;
        if (n.contains("cherry") || n.contains("azalea")) return 0xFFFFFF;
        if (n.startsWith("minecraft:") && (n.contains("leaves") || n.contains("vine"))) return 0x6FA83A;
        if (n.contains("grass") || n.contains("fern") || n.contains("bush")) return 0x86BD59;
        if (n.contains("lily_pad")) return 0x208030;
        if (n.contains("water")) return 0x3F76E4;
        return 0xFFFFFF;
    }
    static Face[] caixa(double x0, double y0, double z0, double x1, double y1, double z1, String tex, int tinta) throws IOException {
        List<Face> l = new ArrayList<>(); String id = "vistas:caixa" + tex; Map<String, Object> faces = new LinkedHashMap<>(); for (String s : LADOS) faces.put(s, new HashMap<>(Map.of("texture", "#t")));
        MODELOS.put(id, new Modelo(Map.of("t", tex), List.of(new HashMap<>(Map.of("from", List.of(x0 * 16, y0 * 16, z0 * 16), "to", List.of(x1 * 16, y1 * 16, z1 * 16), "faces", faces)))));
        montar(l, id, 0, 0, ""); l.forEach(f -> f.tinta = tinta);
        return l.toArray(Face[]::new);
    }
    static boolean serve(Map<String, Object> w, Map<String, String> p) {
        if (w.get("OR") != null) return lista(w.get("OR")).stream().anyMatch(o -> serve(obj(o), p));
        if (w.get("AND") != null) return lista(w.get("AND")).stream().allMatch(o -> serve(obj(o), p));
        for (Map.Entry<String, Object> e : w.entrySet()) if (!Arrays.asList(String.valueOf(e.getValue()).split("\\|")).contains(p.get(e.getKey()))) return false;
        return true;
    }
    static void aplicar(List<Face> l, Object v, String nome) throws IOException {
        Map<String, Object> m = obj(v instanceof List<?> x ? x.get(0) : v);
        if (m.get("model") != null) montar(l, (String) m.get("model"), (int) num(m.get("x"), 0), (int) num(m.get("y"), 0), nome);
    }
    static Bloco bloco(String s) throws IOException {
        Bloco b = new Bloco(); int c = s.indexOf('['); b.nome = c < 0 ? s : s.substring(0, c); String n = b.nome.substring(b.nome.indexOf(':') + 1);
        if (c > 0) for (String q : s.substring(c + 1, s.length() - 1).split(",")) { String[] k = q.split("="); b.p.put(k[0], k[1]); }
        b.luz = luz(s, b);
        if (n.equals("air") || n.equals("cave_air") || n.equals("light") || n.equals("marcador") || n.equals("structure_void")) { b.ar = true; return b; }
        if (n.equals("water")) { b.agua = true; b.faces = caixa(0, 0, 0, 1, .9, 1, "minecraft:block/water_still", 0x3F76E4); return b; }
        String f = b.p.get("facing");
        String cor = n.replaceAll("_(wall_banner|banner|bed)$", "");
        if (n.endsWith("_wall_banner")) { double g = .1; b.faces = switch (f) { case "south" -> caixa(.08, -.85, 0, .92, .95, g, "minecraft:block/" + cor + "_wool", 0xFFFFFF); case "north" -> caixa(.08, -.85, 1 - g, .92, .95, 1, "minecraft:block/" + cor + "_wool", 0xFFFFFF); case "east" -> caixa(0, -.85, .08, g, .95, .92, "minecraft:block/" + cor + "_wool", 0xFFFFFF); default -> caixa(1 - g, -.85, .08, 1, .95, .92, "minecraft:block/" + cor + "_wool", 0xFFFFFF); }; return b; }
        if (n.endsWith("_banner")) { b.faces = caixa(.1, .1, .44, .9, 1, .56, "minecraft:block/" + cor + "_wool", 0xFFFFFF); return b; }
        if (n.endsWith("_bed")) { b.faces = caixa(0, .1, 0, 1, .56, 1, "minecraft:block/" + cor + "_wool", 0xFFFFFF); return b; }
        if (n.equals("chest") || n.equals("ender_chest") || n.equals("trapped_chest")) { b.faces = caixa(.06, 0, .06, .94, .88, .94, "minecraft:block/" + (n.equals("ender_chest") ? "obsidian" : "oak_planks"), 0xFFFFFF); return b; }
        if (n.endsWith("skull") || n.endsWith("head") && b.nome.startsWith("minecraft")) { b.faces = caixa(.25, 0, .25, .75, .5, .75, "minecraft:block/bone_block_side", 0xFFFFFF); return b; }
        List<Face> l = new ArrayList<>(); Map<String, Object> j = json(b.nome, "blockstates/");
        if (j == null) FALTA.add("blockstate " + b.nome);
        else if (j.get("multipart") != null) { for (Object o : lista(j.get("multipart"))) { Map<String, Object> q = obj(o); if (q.get("when") == null || serve(obj(q.get("when")), b.p)) aplicar(l, q.get("apply"), b.nome); } }
        else if (j.get("variants") != null) for (Map.Entry<String, Object> e : obj(j.get("variants")).entrySet()) {
            boolean ok = true;
            for (String q : e.getKey().split(",")) { String[] k = q.split("="); if (k.length == 2 && !k[1].equals(b.p.get(k[0]))) ok = false; }
            if (ok) { aplicar(l, e.getValue(), b.nome); break; }
        }
        if (l.isEmpty()) { FALTA.add("sem desenho " + s); return b; }
        b.faces = l.toArray(Face[]::new); cubo(b);
        return b;
    }
    /** Cubo cheio e opaco: caminho rápido e bloqueio de luz. */
    static void cubo(Bloco b) {
        Face[] q = new Face[6]; int cheias = 0;
        for (Face f : b.faces) {
            if (Math.abs(f.uu2 - 1) > 1e-6 || Math.abs(f.vv2 - 1) > 1e-6) continue;
            double p = ponto(f.o, f.n); if (Math.abs(p - (f.lado == 1 || f.lado == 3 || f.lado == 5 ? 1 : 0)) > 1e-6) continue;
            if (f.t.furada || f.t.vidro) continue;
            if (q[f.lado] == null) cheias++;
            q[f.lado] = f;
        }
        if (cheias == 6) { b.opaco = true; if (b.faces.length == 6) b.cubo = q; }
    }

    // ---------- luz ----------
    static final Map<String, Integer> LUZ = new HashMap<>();
    static int luz(String s, Bloco b) {
        String n = b.nome.substring(b.nome.indexOf(':') + 1);
        if (n.equals("light")) return Integer.parseInt(b.p.getOrDefault("level", "15"));
        if (n.contains("candle") && !n.contains("cake")) return "true".equals(b.p.get("lit")) ? 3 * Integer.parseInt(b.p.getOrDefault("candles", "1")) : 0;
        if ("false".equals(b.p.get("lit"))) return 0;
        Integer v = LUZ.get(b.nome);
        return v == null ? 0 : v;
    }

    // ---------- cidade ----------
    static int X, Y, Z; static short[] G; static Bloco[] P; static byte[] LB, LC; static int chao = 6;
    static int i(int x, int y, int z) { return x + X * (z + Z * y); }
    static Bloco em(int x, int y, int z) { return x < 0 || y < 0 || z < 0 || x >= X || y >= Y || z >= Z ? null : P[G[i(x, y, z)]]; }
    static void carregar(String arq) throws IOException {
        DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(new FileInputStream(arq)))); in.readByte(); in.readUTF(); Map<String, Object> d = obj(tag(in, 10));
        X = (Short) d.get("Width"); Y = (Short) d.get("Height"); Z = (Short) d.get("Length"); G = new short[X * Y * Z];
        Map<String, Object> pal = obj(d.get("Palette")); List<Bloco> l = new ArrayList<>(Collections.nCopies(pal.size(), null));
        for (Map.Entry<String, Object> e : pal.entrySet()) l.set((Integer) e.getValue(), bloco(e.getKey()));
        byte[] bd = (byte[]) d.get("BlockData"); int p = 0;
        for (int k = 0; k < G.length; k++) { int v = 0, s = 0; byte b; do { b = bd[p++]; v |= (b & 127) << s; s += 7; } while (b < 0); G[k] = (short) v; }
        Map<String, Integer> domum = new HashMap<>();
        for (Object o : lista(d.get("BlockEntities"))) {                     // Domum Ornamentum: a textura vem do block entity
            Map<String, Object> t = obj(o); if (t.get("textureData") == null) continue;
            int[] c = (int[]) t.get("Pos"); Object[] v = obj(t.get("textureData")).values().toArray(); String q = (String) v[v.length - 1]; Integer k = domum.get(q);
            if (k == null) { Bloco b = bloco(q); if (b.cubo == null) b = bloco("minecraft:oak_planks"); k = l.size(); l.add(b); domum.put(q, k); }
            G[i(c[0], c[1], c[2])] = (short) (int) k;
        }
        if (skins != null) for (Object o : lista(d.get("BlockEntities"))) {  // moradores: a skin em um boneco parado, no lugar do marcador
            Map<String, Object> t = obj(o); String id = String.valueOf(t.get("npc")); File f = new File(skins, id + ".png"); if (!f.exists()) continue;
            int[] c = (int[]) t.get("Pos"); int giro = t.get("yaw") instanceof Integer v ? v : (int) (Math.round(Math.toDegrees(Math.atan2(Z - X / 2 - .5 - c[2], X / 2 - c[0])) - 90 + 720) + 45) / 90 * 90 % 360;
            boolean sentado = id.equals("rei"); Face[] corpo = sentado ? imperador(rei == null ? f : rei, giro) : boneco(id, f, giro, t.get("yaw") != null);
            for (int k = 0; k < 330; k++) {                                   // o corpo passa da célula do marcador: as vizinhas também o mostram
                int dx = k % 11 - 5, dy = k / 55, dz = k / 11 % 5 - 2, x = c[0] + dx, y = c[1] + dy, z = c[2] + dz; if (x < 0 || z < 0 || y >= Y || x >= X || z >= Z) continue;
                Bloco a = l.get(G[i(x, y, z)]); if (!a.ar && (!sentado || a.cubo != null || a.opaco)) continue;
                Bloco b = new Bloco(); b.nome = "vistas:" + id; b.luz = a.luz; b.pessoa = true; b.faces = daCelula(corpo, -dx, -dy, -dz); if (b.faces.length == 0) continue;
                if (!a.ar) { if (a.luz > 7) for (Face q : a.faces) q.acesa = true; Face[] q = Arrays.copyOf(b.faces, b.faces.length + a.faces.length); System.arraycopy(a.faces, 0, q, b.faces.length, a.faces.length); b.faces = q; }
                G[i(x, y, z)] = (short) l.size(); l.add(b);
            }
        }
        P = l.toArray(Bloco[]::new); luzes();
    }
    static File skins, rei;
    /** O corpo do jogador com as duas camadas da skin, montado com as mesmas matrizes do jogo; os guardas, na pose do GuardPose e com o fuzil na mão. */
    static Face[] boneco(String id, File arq, int giro, boolean guarda) throws IOException {
        String tex = "vistas:npc/" + id; if (!TEX.containsKey(tex)) { BufferedImage im = ImageIO.read(arq); Tex t = new Tex(); t.w = t.h = 64; t.px = im.getRGB(0, 0, 64, 64, null, 0, 64); t.furada = true; TEX.put(tex, t); }
        // u v largura altura fundo, canto x y na parte, pivô x y, camada de cima, braço (1 direito, 2 esquerdo)
        int[][] cx = {{0, 0, 8, 8, 8, -4, -8, 0, 0, 0, 0}, {32, 0, 8, 8, 8, -4, -8, 0, 0, 1, 0}, {16, 16, 8, 12, 4, -4, 0, 0, 0, 0, 0}, {16, 32, 8, 12, 4, -4, 0, 0, 0, 1, 0}, {40, 16, 4, 12, 4, -3, -2, -5, 2, 0, 1}, {40, 32, 4, 12, 4, -3, -2, -5, 2, 1, 1},
            {32, 48, 4, 12, 4, -1, -2, 5, 2, 0, 2}, {48, 48, 4, 12, 4, -1, -2, 5, 2, 1, 2}, {0, 16, 4, 12, 4, -2, 0, -2, 12, 0, 0}, {0, 32, 4, 12, 4, -2, 0, -2, 12, 1, 0}, {16, 48, 4, 12, 4, -2, 0, 2, 12, 0, 0}, {0, 48, 4, 12, 4, -2, 0, 2, 12, 1, 0}};
        double[][] mundo = mundo(giro, 1), braco = mul(desl(-5, 2, 0), pose("RIGHT")); List<Face> l = new ArrayList<>();
        for (int[] b : cx) {
            double[][] m = desl(b[7], b[8], 0); if (guarda && b[10] > 0) m = mul(m, pose(b[10] == 1 ? "RIGHT" : "LEFT"));
            caixaDoJogo(l, tex, 64, 64, b[0], b[1], b[2], b[3], b[4], b[5], b[6], -b[4] / 2., b[9] == 1 ? b[1] == 0 ? .5 : .25 : 0, mul(mundo, m));
        }
        if (guarda) { List<Face> a = new ArrayList<>(); montar(a, FUZIL, 0, 0, ""); girar(a, mul(mul(mundo, mul(braco, mul(giro('x', -90), mul(giro('y', 180), desl(1, 2, -10))))), mostrar("thirdperson_righthand"))); l.addAll(a); }
        return l.toArray(Face[]::new);
    }
    /** Do espaço do modelo (y para baixo, chão em 24) para o do mundo, no meio da célula. */
    static double[][] mundo(int giro, double e) { return mul(desl(8, 0, 8), mul(giro('y', 180 - giro), new double[][]{{-e, 0, 0, 0}, {0, -e, 0, 24.016 * e}, {0, 0, e, 0}})); }
    /** Uma caixa do ModelPart, com a textura aberta do jeito do jogo. O y do modelo cresce para baixo: a face "up" do cubo é a sola. */
    static void caixaDoJogo(List<Face> l, String tex, double lt, double at, double u, double v, double w, double h, double p, double x, double y, double z, double g, double[][] m) throws IOException {
        Map<String, Object> f = new LinkedHashMap<>(); double a = 16 / lt, b = 16 / at;
        f.put("north", uv(a, b, u + p + w, v + p + h, -w, -h)); f.put("south", uv(a, b, u + 2 * p + 2 * w, v + p + h, -w, -h)); f.put("west", uv(a, b, u + p, v + p + h, -p, -h)); f.put("east", uv(a, b, u + 2 * p + w, v + p + h, -p, -h)); f.put("down", uv(a, b, u + p, v, w, p)); f.put("up", uv(a, b, u + p + w, v, w, p));
        MODELOS.put("vistas:b", new Modelo(Map.of("t", tex), List.of(new HashMap<>(Map.of("from", List.of(x - g, y - g, z - g), "to", List.of(x + w + g, y + h + g, z + p + g), "faces", f))))); List<Face> parte = new ArrayList<>(); montar(parte, "vistas:b", 0, 0, ""); girar(parte, m); l.addAll(parte);
    }
    /** O imperador no trono: o imperador.json que o jogo lê, a cabeça da skin e a roda do dharma em repouso. */
    static Face[] imperador(File skin, int giro) throws IOException {
        Path r = Path.of(BRIDGE, "resources/assets/soberania_bridge"); Map<String, Object> j = obj(Json.ler(Files.readString(r.resolve("models/entity/imperador.json")))), cab = obj(j.get("head")); List<Face> l = new ArrayList<>(); double[] pc = v3(cab.get("pivot")); List<Object> dim = lista(j.get("texture"));
        BufferedImage im = ImageIO.read(r.resolve("textures/entity/imperador.png").toFile()), br = ImageIO.read(r.resolve("textures/entity/imperador_brilho.png").toFile()); Tex t = new Tex(); t.w = im.getWidth(); t.h = im.getHeight(); t.px = im.getRGB(0, 0, t.w, t.h, null, 0, t.w); t.brilho = br.getRGB(0, 0, t.w, t.h, null, 0, t.w); t.furada = true; TEX.put("vistas:imperador", t);
        im = ImageIO.read(skin); t = new Tex(); t.w = t.h = 64; t.px = im.getRGB(0, 0, 64, 64, null, 0, 64); t.furada = true; TEX.put("vistas:npc/rei", t); boolean magro = im.getRGB(55, 24) >>> 24 == 0;
        im = ImageIO.read(r.resolve("textures/entity/roda_do_dharma.png").toFile()); t = new Tex(); t.w = 64; t.h = 16; t.px = im.getRGB(0, 0, 64, 16, null, 0, 64); t.furada = true; TEX.put("vistas:roda", t);
        double[][] mundo = mundo(giro, (Double) j.get("scale")), cabeca = mul(mundo, mul(desl(pc[0], pc[1], pc[2]), giros(v3(cab.get("rotation")))));
        Map<String, Object> c = obj(j.get("weapon")); double[] pv = v3(c.get("pivot")), gira = v3(c.get("yaw")); List<Object> sobe = lista(c.get("bob"));      // as contas são as do Disassembler
        double[][] arma = soArma ? mul(mundo, desl(2, -15, 0)) : mul(mundo, mul(desl(pv[0], pv[1] + (Double) sobe.get(0) * Math.sin(volta(sobe.get(1))), pv[2]), giro('y', gira[0] + gira[1] * Math.sin(volta(gira[2])))));
        Map<Object, double[][]> grupo = Map.of("cabeca", cabeca, "arma", arma, "pulso", arma, "energia", arma); if (soArma) l = new ArrayList<>();
        for (Object o : lista(j.get("parts"))) {
            Map<String, Object> p = obj(o); if (soArma && grupo.getOrDefault(p.get("group"), mundo) != arma) continue; double[] v = v3(p.get("pivot")); double[][] m = mul(grupo.getOrDefault(p.get("group"), mundo), mul(desl(v[0], v[1], v[2]), giros(v3(p.get("rotation")))));
            for (Object q : lista(p.get("boxes"))) { Map<String, Object> b = obj(q); double[] a = v3(b.get("from")), e = v3(b.get("size")); List<Object> uv = lista(b.get("uv")); caixaDoJogo(l, "vistas:imperador", (Double) dim.get(0), (Double) dim.get(1), (Double) uv.get(0), (Double) uv.get(1), e[0], e[1], e[2], a[0], a[1], a[2], 0, m); }
            for (Object q : lista(p.get("skin"))) { Map<String, Object> b = obj(q); double[] a = v3(b.get("from")), e = v3(b.get("size")); List<Object> uv = lista(b.get("uv")); double fino = magro && Boolean.TRUE.equals(b.get("arm")) ? .5 : 0; caixaDoJogo(l, "vistas:npc/rei", 64, 64, (Double) uv.get(0), (Double) uv.get(1), e[0] - 2 * fino, e[1], e[2], a[0] + fino, a[1], a[2], (Double) b.get("grow"), m); }
        }
        if (soArma) return l.toArray(Face[]::new);
        for (int k = 0; k < 2; k++) caixaDoJogo(l, "vistas:npc/rei", 64, 64, 32 * k, 0, 8, 8, 8, -4, -8, -4, .5 * k, cabeca);
        double[][] eixo = mul(mundo, mul(desl(pc[0], pc[1] - 13.5, pc[2]), giro('x', -9)));                          // as medidas são as do DharmaWheelModel e do DharmaWheelLayer
        double[][] cubo = {{24, 0, 3, 3, 3, -1.5, -1.5, -1.5}, {36, 0, 2, 4.5, 2, -1, -2.25, -1}, {24, 0, 3, 2.5, 3, -1.5, -1.25, -1.5}}; double n = 2 * 7 * Math.tan(Math.PI / 16);
        double[][] raio = {{12, 0, 1, 1, 4.5, -.5, -.5, 1}, {0, 7, n, 2.3, 2, -n / 2, -1.15, 5}, {12, 7, 1, 1, .5, -.5, -.5, 7}, {24, 7, 2, 2, 1.25, -1, -1, 7.5}, {36, 7, 1, 1, .75, -.5, -.5, 8.75}}, aro = {{0, 0, n, 2, 2, -n / 2, -1, 5}};
        for (int k = 0; k < 3; k++) roda(l, cubo[k], mul(eixo, giro('y', k == 2 ? 45 : 0)));
        for (int k = 0; k < 8; k++) { for (double[] b : raio) roda(l, b, mul(eixo, giro('y', 45 * k))); roda(l, aro[0], mul(eixo, giro('y', 45 * k + 22.5))); }
        return l.toArray(Face[]::new);
    }
    static boolean soArma; static double tique; static double volta(Object p) { return 2 * Math.PI * (tique % (Double) p) / (Double) p; }
    static void roda(List<Face> l, double[] b, double[][] m) throws IOException { caixaDoJogo(l, "vistas:roda", 64, 16, b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[7], 0, m); }
    static double[][] giros(double[] g) { return mul(giro('z', g[2]), mul(giro('y', g[1]), giro('x', g[0]))); }
    static boolean campo = true; static final String FUZIL = "soberania:item/fuzil_arcano";
    static double[][] pose(String lado) throws IOException {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(lado + "_ARM = \\{([^}]*)}").matcher(Files.readString(Path.of(BRIDGE, "java/io/github/felipebfranco/soberania/bridge/client/GuardPose.java"))); m.find();
        String[] q = m.group(1).replace("F", "").split(","); return mul(giro('z', Double.parseDouble(q[2].trim())), mul(giro('y', Double.parseDouble(q[1].trim())), giro('x', Double.parseDouble(q[0].trim()))));
    }
    /** A transformação "display" do modelo, como o ItemTransform do jogo. */
    static double[][] mostrar(String onde) throws IOException {
        Map<String, Object> d = obj(obj(json(FUZIL, "models/").get("display")).get(onde)); double[] g = v3(d.get("rotation")), t = v3(d.get("translation")), e = v3(d.get("scale"));
        return mul(desl(t[0], t[1], t[2]), mul(giro('x', g[0]), mul(giro('y', g[1]), mul(giro('z', g[2]), mul(new double[][]{{e[0], 0, 0, 0}, {0, e[1], 0, 0}, {0, 0, e[2], 0}}, desl(-8, -8, -8))))));
    }
    static double[][] desl(double x, double y, double z) { return new double[][]{{1, 0, 0, x}, {0, 1, 0, y}, {0, 0, 1, z}}; }
    static double[][] giro(char e, double g) {
        double s = Math.sin(Math.toRadians(g)), c = Math.cos(Math.toRadians(g)); return e == 'x' ? new double[][]{{1, 0, 0, 0}, {0, c, -s, 0}, {0, s, c, 0}} : e == 'y' ? new double[][]{{c, 0, s, 0}, {0, 1, 0, 0}, {-s, 0, c, 0}} : new double[][]{{c, -s, 0, 0}, {s, c, 0, 0}, {0, 0, 1, 0}};
    }
    static double[][] mul(double[][] a, double[][] b) { double[][] r = new double[3][4]; for (int i = 0; i < 3; i++) for (int j = 0; j < 4; j++) r[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j] + (j == 3 ? a[i][3] : 0); return r; }
    /** Leva as faces (em blocos) por uma matriz em pixels e refaz a normal, que aponta para fora do corpo. */
    static void girar(List<Face> l, double[][] m) {
        for (Face f : l) {
            double[][] v = {f.o, f.u, f.v, f.n}, r = new double[4][3]; for (int k = 0; k < 4; k++) for (int i = 0; i < 3; i++) r[k][i] = m[i][0] * v[k][0] + m[i][1] * v[k][1] + m[i][2] * v[k][2] + (k == 0 ? m[i][3] / 16 : 0);
            f.o = r[0]; f.u = r[1]; f.v = r[2]; f.n = norma(r[3]); f.uu2 = ponto(f.u, f.u); f.vv2 = ponto(f.v, f.v); f.lado = Math.abs(f.n[1]) > .7 ? f.n[1] > 0 ? 1 : 0 : Math.abs(f.n[2]) > Math.abs(f.n[0]) ? f.n[2] < 0 ? 2 : 3 : f.n[0] < 0 ? 4 : 5;
        }
    }
    /** Um corpo maior que a célula é repartido: cada célula guarda só as faces que passam por ela. */
    static Face[] daCelula(Face[] corpo, double x, double y, double z) {
        return Arrays.stream(corpo).map(f -> mover(f, x, y, z)).filter(f -> { for (int k = 0; k < 3; k++) if (f.o[k] + Math.min(0, f.u[k]) + Math.min(0, f.v[k]) > 1.001 || f.o[k] + Math.max(0, f.u[k]) + Math.max(0, f.v[k]) < -.001) return false; return true; }).toArray(Face[]::new);
    }
    static Face mover(Face f, double x, double y, double z) {
        Face n = new Face(); n.o = new double[]{f.o[0] + x, f.o[1] + y, f.o[2] + z}; n.u = f.u; n.v = f.v; n.n = f.n; n.u0 = f.u0; n.v0 = f.v0; n.uu = f.uu; n.uv = f.uv; n.vu = f.vu; n.vv = f.vv; n.uu2 = f.uu2; n.vv2 = f.vv2; n.t = f.t; n.tinta = f.tinta; n.lado = f.lado; n.acesa = f.acesa; return n;
    }
    /** Só o fuzil, parado no ar e no tamanho do modelo (3 blocos), para olhar de perto. */
    static void soFuzil() throws IOException {
        X = Y = Z = 9; chao = 0; campo = false; G = new short[X * Y * Z]; Bloco ar = new Bloco(); ar.nome = "minecraft:air"; ar.ar = true; List<Bloco> l = new ArrayList<>(List.of(ar)); List<Face> a = new ArrayList<>(); montar(a, FUZIL, 0, 0, "");
        for (int x = 2; x < 7; x++) for (int y = 2; y < 7; y++) for (int z = 2; z < 7; z++) { Bloco b = new Bloco(); b.nome = "vistas:fuzil"; b.pessoa = true; b.faces = daCelula(a.toArray(Face[]::new), 4 - x, 4 - y, 4 - z); G[i(x, y, z)] = (short) l.size(); l.add(b); }
        P = l.toArray(Bloco[]::new); luzes();
    }
    /** A arma do imperador sozinha, de perfil. */
    static void soArma() throws IOException {
        soArma = true; X = Z = 9; Y = 7; chao = 0; campo = false; G = new short[X * Y * Z]; Bloco ar = new Bloco(); ar.nome = "minecraft:air"; ar.ar = true; List<Bloco> l = new ArrayList<>(List.of(ar)); Face[] a = imperador(rei, 0);
        for (int x = 0; x < 9; x++) for (int y = 0; y < 7; y++) for (int z = 2; z < 7; z++) { Bloco b = new Bloco(); b.nome = "vistas:arma"; b.pessoa = true; b.faces = daCelula(a, 4 - x, 1 - y, 4 - z); if (b.faces.length == 0) continue; G[i(x, y, z)] = (short) l.size(); l.add(b); }
        P = l.toArray(Bloco[]::new); luzes();
    }
    static Object uv(double a, double b, double u, double v, double w, double h) { return new HashMap<>(Map.of("texture", "#t", "uv", List.of(u * a, v * b, (u + w) * a, (v + h) * b))); }
    static void luzes() {
        LB = new byte[G.length]; LC = new byte[G.length]; ArrayDeque<Integer> f = new ArrayDeque<>();
        for (int k = 0; k < G.length; k++) if (P[G[k]].luz > 0) { LB[k] = (byte) P[G[k]].luz; f.add(k); }
        espalhar(LB, f);
        for (int z = 0; z < Z; z++) for (int x = 0; x < X; x++) for (int y = Y - 1; y >= 0; y--) { Bloco b = P[G[i(x, y, z)]]; if (b.opaco) break; if (b.agua || b.nome.endsWith("leaves")) { LC[i(x, y, z)] = 13; f.add(i(x, y, z)); break; } LC[i(x, y, z)] = 15; f.add(i(x, y, z)); }
        for (int y = chao + 1; y < Y; y++) for (int z = 0; z < Z; z++) for (int x = 0; x < X; x++) if ((x == 0 || z == 0 || x == X - 1 || z == Z - 1) && !P[G[i(x, y, z)]].opaco && LC[i(x, y, z)] < 14) { LC[i(x, y, z)] = 14; f.add(i(x, y, z)); }
        espalhar(LC, f);
    }
    static void espalhar(byte[] L, ArrayDeque<Integer> f) {
        while (!f.isEmpty()) {
            int k = f.poll(), x = k % X, z = k / X % Z, y = k / (X * Z), v = L[k] - 1;
            if (v <= 0) continue;
            for (int[] d : VIZ) { int a = x + d[0], b = y + d[1], c = z + d[2]; if (a < 0 || b < 0 || c < 0 || a >= X || b >= Y || c >= Z) continue; int q = i(a, b, c); if (L[q] < v && !P[G[q]].opaco) { L[q] = (byte) v; f.add(q); } }
        }
    }
    static final int[][] VIZ = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    // ---------- vetores ----------
    static double[] menos(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
    static double[] cruz(double[] a, double[] b) { return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
    static double ponto(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double[] norma(double[] a) { double l = Math.sqrt(ponto(a, a)); return l == 0 ? a : new double[]{a[0] / l, a[1] / l, a[2] / l}; }

    // ---------- raios ----------
    static final class Cena { boolean noite, corte; int x0, y0, z0, x1, y1, z1; double[] sol = norma(new double[]{.45, .8, .62}); boolean perto; }
    static final double[] SOMBRA = {.55, 1, .8, .86, .66, .72};
    static final class Raio { double r, g, b, luz; }

    /** Segue o raio; devolve a cor em {@code s}. Vidro e água misturam e deixam passar. */
    static void tracar(Cena c, double ox, double oy, double oz, double dx, double dy, double dz, Raio s, boolean fundo) {
        double t0 = 0, t1 = 1e9; double[] o = {ox, oy, oz}, d = {dx, dy, dz}; int[] lo = {c.x0, c.y0, c.z0}, hi = {c.x1 + 1, c.y1 + 1, c.z1 + 1}; int lado = -1;
        for (int k = 0; k < 3; k++) {
            if (Math.abs(d[k]) < 1e-12) { if (o[k] < lo[k] || o[k] > hi[k]) { t0 = 1; t1 = 0; } continue; }
            double a = (lo[k] - o[k]) / d[k], b = (hi[k] - o[k]) / d[k]; if (a > b) { double q = a; a = b; b = q; }
            if (a > t0) { t0 = a; lado = k == 0 ? d[0] > 0 ? 4 : 5 : k == 1 ? d[1] > 0 ? 0 : 1 : d[2] > 0 ? 2 : 3; }
            t1 = Math.min(t1, b);
        }
        double passa = 1; s.r = s.g = s.b = s.luz = 0;
        if (t0 < t1) {
            double e = t0 + 1e-7; int x = (int) Math.floor(ox + dx * e), y = (int) Math.floor(oy + dy * e), z = (int) Math.floor(oz + dz * e);
            int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1; double ax = Math.abs(1 / dx), ay = Math.abs(1 / dy), az = Math.abs(1 / dz);
            double mx = ((dx > 0 ? x + 1 : x) - ox) / dx, my = ((dy > 0 ? y + 1 : y) - oy) / dy, mz = ((dz > 0 ? z + 1 : z) - oz) / dz; double t = t0; double[] cor = new double[4];
            while (x >= c.x0 && x <= c.x1 && y >= c.y0 && y <= c.y1 && z >= c.z0 && z <= c.z1) {
                Bloco b = P[G[i(x, y, z)]];
                if (!b.ar) {
                    if (b.cubo != null) {
                        if (lado < 0) { s.r = s.g = s.b = 0; return; }
                        Face f = b.cubo[lado]; double hx = ox + dx * t, hy = oy + dy * t, hz = oz + dz * t; cor(c, b, f, x, y, z, hx, hy, hz, lado, cor);
                        s.r += cor[0] * passa; s.g += cor[1] * passa; s.b += cor[2] * passa; if (b.luz > 6) s.luz += passa * b.luz / 15; return;
                    }
                    double sai = Math.min(mx, Math.min(my, mz)) + 1e-9, feito = t - 1e-9;                              // dentro da célula, do mais perto ao mais longe
                    while (true) {
                        Face melhor = null; double mt = 1e18;
                        for (Face f : b.faces) {
                            double q = f.n[0] * dx + f.n[1] * dy + f.n[2] * dz; if (Math.abs(q) < 1e-9) continue;
                            double h = (f.n[0] * (f.o[0] + x - ox) + f.n[1] * (f.o[1] + y - oy) + f.n[2] * (f.o[2] + z - oz)) / q; if (h <= feito || h >= mt || b.pessoa && h > sai) continue;
                            double px = ox + dx * h - x - f.o[0], py = oy + dy * h - y - f.o[1], pz = oz + dz * h - z - f.o[2];
                            double u = (px * f.u[0] + py * f.u[1] + pz * f.u[2]) / f.uu2, v = (px * f.v[0] + py * f.v[1] + pz * f.v[2]) / f.vv2; if (u < -1e-6 || v < -1e-6 || u > 1 + 1e-6 || v > 1 + 1e-6) continue;
                            if (f.t.furada && (amostra(f, u, v) >>> 24) < 26) continue;
                            if (b.agua && q > 0) continue;
                            mt = h; melhor = f;
                        }
                        if (melhor == null) break;
                        int l = melhor.lado; if (melhor.n[0] * dx + melhor.n[1] * dy + melhor.n[2] * dz > 0) l ^= 1;
                        if (b.agua && vizinhaAgua(x, y, z, l)) { feito = mt; continue; }
                        cor(c, b, melhor, x, y, z, ox + dx * mt, oy + dy * mt, oz + dz * mt, l, cor); double a = b.agua ? .72 : cor[3] > .98 ? 1 : Math.max(.35, cor[3]);
                        s.r += cor[0] * passa * a; s.g += cor[1] * passa * a; s.b += cor[2] * passa * a; if (b.luz > 6) s.luz += passa * a * b.luz / 15; passa *= 1 - a;
                        if (passa < .02) return;
                        feito = mt + 1e-9;
                    }
                }
                if (mx < my && mx < mz) { x += sx; t = mx; mx += ax; lado = sx > 0 ? 4 : 5; }
                else if (my < mz) { y += sy; t = my; my += ay; lado = sy > 0 ? 0 : 1; }
                else { z += sz; t = mz; mz += az; lado = sz > 0 ? 2 : 3; }
            }
        }
        double fr, fg, fb;
        if (fundo && campo && dy < 0 && oy > chao + 1) {                             // campo em volta da cidade
            double t = (chao + .6 - oy) / dy, px = ox + dx * t, pz = oz + dz * t, n = c.perto ? Math.exp(-t / 420) : 1; int q = (int) Math.floor(px) * 73856093 ^ (int) Math.floor(pz) * 19349663; double r = .94 + ((q ^ q >>> 13) & 15) / 130.;
            fr = 104 * r; fg = 148 * r; fb = 70 * r; if (c.noite) { fr *= .12; fg *= .14; fb *= .22; }
            double[] ce = ceu(c, 0); fr = fr * n + ce[0] * (1 - n); fg = fg * n + ce[1] * (1 - n); fb = fb * n + ce[2] * (1 - n);
        } else { double[] ce = ceu(c, c.perto ? Math.max(0, dy) : .5); fr = ce[0]; fg = ce[1]; fb = ce[2]; }
        s.r += fr * passa; s.g += fg * passa; s.b += fb * passa;
    }
    static double[] ceu(Cena c, double h) {
        double k = Math.min(1, h * 1.6);
        return c.noite ? new double[]{34 - 22 * k, 26 - 14 * k, 58 - 26 * k} : new double[]{214 - 92 * k, 226 - 62 * k, 240 - 8 * k};
    }
    static boolean vizinhaAgua(int x, int y, int z, int l) { Bloco b = em(x + VIZ[l][0], y + VIZ[l][1], z + VIZ[l][2]); return b != null && (b.agua || l != 1 && b.opaco); }
    static boolean brilha(Face f, double u, double v) {
        if (f.t.brilho == null) return false; double a = f.u0 + f.uu * u + f.vu * v, b = f.v0 + f.uv * u + f.vv * v; int x = (int) (a * f.t.w), y = (int) (b * f.t.h);
        return f.t.brilho[Math.max(0, Math.min(f.t.w - 1, x)) + f.t.w * Math.max(0, Math.min(f.t.h - 1, y))] >>> 24 > 25;
    }
    static int amostra(Face f, double u, double v) {
        double a = f.u0 + f.uu * u + f.vu * v, b = f.v0 + f.uv * u + f.vv * v; int x = (int) (a * f.t.w), y = (int) (b * f.t.h);
        return f.t.px[Math.max(0, Math.min(f.t.w - 1, x)) + f.t.w * Math.max(0, Math.min(f.t.h - 1, y))];
    }
    static void cor(Cena c, Bloco b, Face f, int x, int y, int z, double hx, double hy, double hz, int l, double[] s) {
        double px = hx - x - f.o[0], py = hy - y - f.o[1], pz = hz - z - f.o[2]; double u = (px * f.u[0] + py * f.u[1] + pz * f.u[2]) / f.uu2, v = (px * f.v[0] + py * f.v[1] + pz * f.v[2]) / f.vv2;
        int q = amostra(f, u, v); s[3] = (q >>> 24) / 255.; double r = (q >> 16 & 255) * (f.tinta >> 16 & 255) / 255., g = (q >> 8 & 255) * (f.tinta >> 8 & 255) / 255., a = (q & 255) * (f.tinta & 255) / 255.;
        // célula iluminada: a da frente se a face encosta na borda, senão a própria
        double fx = hx - x, fy = hy - y, fz = hz - z; if (b.pessoa) { fx = Math.max(0, Math.min(1, fx)); fy = Math.max(0, Math.min(1, fy)); fz = Math.max(0, Math.min(1, fz)); }
        boolean borda = !b.pessoa && switch (l) { case 0 -> fy < .02; case 1 -> fy > .98; case 2 -> fz < .02; case 3 -> fz > .98; case 4 -> fx < .02; default -> fx > .98; };
        int cx = x, cy = y, cz = z; if (borda) { cx += VIZ[l][0]; cy += VIZ[l][1]; cz += VIZ[l][2]; }
        double[] L = new double[2]; suave(cx, cy, cz, l, fx, fy, fz, L); double lb = L[0], lc = L[1];
        if (b.luz > 6 && !b.pessoa) lb = Math.max(lb, b.luz / 15. * 1.1); boolean acesa = f.acesa || brilha(f, u, v); if (acesa) lb = 1.1;
        double sol = 1;
        if (!c.noite) { double nl = VIZ[l][0] * c.sol[0] + VIZ[l][1] * c.sol[1] + VIZ[l][2] * c.sol[2]; sol = nl > .05 && !sombra(c, hx + VIZ[l][0] * .003, hy + VIZ[l][1] * .003, hz + VIZ[l][2] * .003, x, y, z, borda) ? 1.0 : .64; }
        double k = SOMBRA[l], dia = c.noite ? .10 : lc * sol, n = c.noite ? lc : 0, bl = Math.pow(lb, 1.5);
        double er = Math.max(dia, 0) + n * .02 + bl * (c.noite ? 1.02 : .45) * 1.0, eg = dia + n * .03 + bl * (c.noite ? .88 : .40), eb = dia + n * .09 + bl * (c.noite ? .68 : .32);
        if (!c.noite) { double cv = lb / (4 - 3 * Math.min(1, lb)), resto = 1 - dia; er = dia + resto * cv; eg = dia + resto * cv * .93; eb = dia + resto * cv * .84; }   // curva de luz do jogo: dentro de casa a lâmpada clareia
        if (!c.noite) { double m = .13; er += m; eg += m; eb += m; } else { er += .015; eg += .02; eb += .05; }
        if (b.luz > 6 && !b.pessoa || acesa) k = 1;
        s[0] = r * Math.min(1.15, er * k); s[1] = g * Math.min(1.15, eg * k); s[2] = a * Math.min(1.15, eb * k);
    }
    /** Luz suavizada pelos quatro cantos, como a do jogo; canto tapado escurece. */
    static void suave(int x, int y, int z, int l, double fx, double fy, double fz, double[] s) {
        int e = l < 2 ? 1 : l < 4 ? 2 : 0; double a = e == 0 ? fy : fx, b = e == 2 ? fy : fz; double sb = 0, sc = 0;
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
            double w = (i == 0 ? 1 - a : a) * (j == 0 ? 1 - b : b); if (w <= 0) continue; int tb = 0, tc = 0, n = 0;
            for (int p = 0; p < 2; p++) for (int q = 0; q < 2; q++) {
                int da = p == 0 ? 0 : i == 0 ? -1 : 1, db = q == 0 ? 0 : j == 0 ? -1 : 1; int cx = x + (e == 0 ? 0 : da), cy = y + (e == 0 ? da : e == 2 ? db : 0), cz = z + (e == 2 ? 0 : db);
                if (cy >= Y || cx < 0 || cz < 0 || cx >= X || cz >= Z) { tc += 15; n++; continue; } if (cy < 0) continue;
                int k = i(cx, cy, cz); if (P[G[k]].opaco) { n++; continue; } tb += LB[k]; tc += LC[k]; n++;
            }
            sb += w * tb / Math.max(1, n); sc += w * tc / Math.max(1, n);
        }
        s[0] = Math.min(1, sb / 15); s[1] = Math.min(1, sc / 15);
    }
    static boolean sombra(Cena c, double ox, double oy, double oz, int bx, int by, int bz, boolean borda) {
        double dx = c.sol[0], dy = c.sol[1], dz = c.sol[2]; int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz); int sx = dx > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double ax = Math.abs(1 / dx), ay = 1 / dy, az = Math.abs(1 / dz), mx = ((dx > 0 ? x + 1 : x) - ox) / dx, my = (y + 1 - oy) / dy, mz = ((dz > 0 ? z + 1 : z) - oz) / dz, t = 0;
        while (y < Y && x >= 0 && z >= 0 && x < X && z < Z) {
            if (y >= 0 && (!c.corte || y <= c.y1)) {
                Bloco b = P[G[i(x, y, z)]];
                if (b.opaco) { if (x != bx || y != by || z != bz) return true; }
                else if (!b.ar && !b.agua && b.faces.length > 0) for (Face f : b.faces) {
                    if (f.t.vidro) continue; double q = f.n[0] * dx + f.n[1] * dy + f.n[2] * dz; if (Math.abs(q) < 1e-9) continue;
                    double h = (f.n[0] * (f.o[0] + x - ox) + f.n[1] * (f.o[1] + y - oy) + f.n[2] * (f.o[2] + z - oz)) / q; if (h <= 1e-3) continue;
                    double px = ox + dx * h - x - f.o[0], py = oy + dy * h - y - f.o[1], pz = oz + dz * h - z - f.o[2], u = (px * f.u[0] + py * f.u[1] + pz * f.u[2]) / f.uu2, v = (px * f.v[0] + py * f.v[1] + pz * f.v[2]) / f.vv2;
                    if (u < 0 || v < 0 || u > 1 || v > 1 || f.t.furada && (amostra(f, u, v) >>> 24) < 26) continue;
                    return true;
                }
            }
            if (mx < my && mx < mz) { x += sx; mx += ax; } else if (my < mz) { y++; my += ay; } else { z += sz; mz += az; }
        }
        return false;
    }

    // ---------- imagem ----------
    interface Camera { void raio(double px, double py, double[] r); }
    static void desenhar(Cena c, Camera cam, int L, int A, File arq, boolean fundo) throws IOException {
        float[] im = new float[L * A * 3], br = new float[L * A]; int S = 2;
        IntStream.range(0, A).parallel().forEach(y -> {
            double[] r = new double[6]; Raio q = new Raio();
            for (int x = 0; x < L; x++) {
                double sr = 0, sg = 0, sb = 0, sl = 0;
                for (int k = 0; k < S * S; k++) { cam.raio(x + (k % S + .5) / S, y + (k / S + .5) / S, r); tracar(c, r[0], r[1], r[2], r[3], r[4], r[5], q, fundo); sr += q.r; sg += q.g; sb += q.b; sl += q.luz; }
                int k = x + L * y; im[k * 3] = (float) sr / (S * S); im[k * 3 + 1] = (float) sg / (S * S); im[k * 3 + 2] = (float) sb / (S * S); br[k] = (float) sl / (S * S);
            }
        });
        if (c.noite) brilho(im, br, L, A);
        BufferedImage o = new BufferedImage(L, A, BufferedImage.TYPE_INT_RGB);
        for (int k = 0; k < L * A; k++) { int v = 0; for (int j = 0; j < 3; j++) v = v << 8 | (int) Math.max(0, Math.min(255, im[k * 3 + j])); o.setRGB(k % L, k / L, v); }
        int topo = 0, ceu = o.getRGB(0, 0);                                     // tira o céu liso de cima das isométricas
        if (!c.perto) while (topo < A - 60 && lisa(o, topo + 30, ceu)) topo++;
        ImageIO.write(topo > 0 ? o.getSubimage(0, topo, L, A - topo) : o, "png", arq);
    }
    /** Halo leve em volta do que emite luz. */
    static void brilho(float[] im, float[] br, int L, int A) {
        float[] h = new float[im.length]; for (int k = 0; k < br.length; k++) for (int j = 0; j < 3; j++) h[k * 3 + j] = im[k * 3 + j] * br[k];
        int R = Math.max(3, L / 260);
        for (int volta = 0; volta < 2; volta++) { h = passada(h, L, A, R, true); h = passada(h, L, A, R, false); }
        for (int k = 0; k < im.length; k++) im[k] += h[k] * .75f;
    }
    static float[] passada(float[] h, int L, int A, int R, boolean hor) {
        float[] o = new float[h.length];
        IntStream.range(0, hor ? A : L).parallel().forEach(i -> { for (int j = 0; j < 3; j++) { float s = 0; int N = hor ? L : A; for (int k = -R; k < N; k++) { if (k + R < N) s += h[pos(i, k + R, L, hor) * 3 + j]; if (k - R - 1 >= 0) s -= h[pos(i, k - R - 1, L, hor) * 3 + j]; if (k >= 0) o[pos(i, k, L, hor) * 3 + j] = s / (2 * R + 1); } } });
        return o;
    }
    static int pos(int i, int k, int L, boolean hor) { return hor ? i * L + k : k * L + i; }

    /** iso: giro (0 = do sudeste, 1 = sudoeste, 2 = noroeste, 3 = nordeste), pixels por bloco, caixa opcional x0 z0 x1 z1 [y1]. */
    static void iso(Cena c, int giro, double e, File arq) throws IOException {
        double az = Math.toRadians(45 + 90 * giro), el = Math.toRadians(32); double[] d = {-Math.sin(az) * Math.cos(el), -Math.sin(el), -Math.cos(az) * Math.cos(el)};
        double[] dir = {Math.cos(az), 0, -Math.sin(az)}, cima = cruz(dir, d); double a0 = 1e9, a1 = -1e9, b0 = 1e9, b1 = -1e9;
        for (int k = 0; k < 8; k++) { double[] p = {(k & 1) == 0 ? c.x0 : c.x1 + 1, (k & 2) == 0 ? Math.max(c.y0, chao - 1) : c.y1 + 1, (k & 4) == 0 ? c.z0 : c.z1 + 1}; double a = ponto(p, dir), b = ponto(p, cima); a0 = Math.min(a0, a); a1 = Math.max(a1, a); b0 = Math.min(b0, b); b1 = Math.max(b1, b); }
        int L = (int) ((a1 - a0) * e) + 16, A = (int) ((b1 - b0) * e) + 16; double fa = a0 - 8 / e, fb = b1 + 8 / e;
        desenhar(c, (px, py, r) -> { double a = fa + px / e, b = fb - py / e; for (int k = 0; k < 3; k++) { r[k] = dir[k] * a + cima[k] * b - d[k] * 900; r[k + 3] = d[k]; } }, L, A, arq, false);
    }
    static void topo(Cena c, double e, File arq) throws IOException {
        desenhar(c, (px, py, r) -> { r[0] = c.x0 + px / e; r[1] = 900; r[2] = c.z0 + py / e; r[3] = 1e-7; r[4] = -1; r[5] = 1e-7; }, (int) ((c.x1 - c.x0 + 1) * e), (int) ((c.z1 - c.z0 + 1) * e), arq, false);
    }
    static void olho(Cena c, double[] p, double[] alvo, double fov, int L, int A, File arq) throws IOException {
        double[] f = norma(menos(alvo, p)), dir = norma(cruz(f, new double[]{0, 1, 0})), cima = cruz(dir, f); double k = Math.tan(Math.toRadians(fov / 2));
        desenhar(c, (px, py, r) -> { double a = (px / L * 2 - 1) * k, b = (1 - py / A * 2) * k * A / L, n = 0; for (int i = 0; i < 3; i++) { r[i] = p[i]; r[i + 3] = f[i] + dir[i] * a + cima[i] * b; n += r[i + 3] * r[i + 3]; } n = Math.sqrt(n); for (int i = 3; i < 6; i++) r[i] /= n; }, L, A, arq, true);
    }

    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true"); System.setProperty("java.util.concurrent.ForkJoinPool.common.parallelism", System.getProperty("fios", "5"));
        Map<String, String> op = new HashMap<>(); List<String> pos = new ArrayList<>(); for (int k = 0; k < a.length; k++) if (a[k].startsWith("--")) op.put(a[k].substring(2), a[++k]); else pos.add(a[k]);
        cliente = new File(op.getOrDefault("cliente", System.getProperty("user.home") + "/Documents/curseforge/minecraft/Install/versions/1.21.1/1.21.1.jar")); mods = new File(op.getOrDefault("mods", "tools/teste/servidor/mods"));
        for (String l : Files.readAllLines(Path.of(op.getOrDefault("luzes", "tools/capital/luzes.txt")))) { String[] q = l.trim().split("\\s+"); if (q.length == 2 && !l.startsWith("#")) LUZ.put(q[0], Integer.parseInt(q[1])); }
        if (op.containsKey("skins")) skins = new File(op.get("skins")); if (op.containsKey("rei")) rei = new File(op.get("rei")); tique = Double.parseDouble(op.getOrDefault("tique", "0")); chao = Integer.parseInt(op.getOrDefault("chao", "6")); long t = System.currentTimeMillis(); if (pos.get(0).equals("fuzil")) soFuzil(); else if (pos.get(0).equals("arma")) soArma(); else carregar(pos.get(0)); System.out.println(X + "x" + Y + "x" + Z + ", " + P.length + " estados, lido em " + (System.currentTimeMillis() - t) + " ms");
        if (!FALTA.isEmpty()) System.out.println("sem desenho no jar: " + FALTA);
        Set<String> so = op.containsKey("so") ? new HashSet<>(Arrays.asList(op.get("so").split(","))) : null; new File(pos.get(1)).mkdirs();
        for (String l : Files.readAllLines(Path.of(pos.get(2)))) {
            String[] q = l.trim().split("\\s+"); if (q.length < 3 || l.startsWith("#") || so != null && !so.contains(q[0])) continue;
            t = System.currentTimeMillis(); Cena c = new Cena(); c.x1 = X - 1; c.y1 = Y - 1; c.z1 = Z - 1; List<Double> n = new ArrayList<>(); for (int k = 2; k < q.length; k++) if (q[k].equals("noite")) c.noite = true; else n.add(Double.parseDouble(q[k]));
            File arq = new File(pos.get(1), q[0] + ".png");
            switch (q[1]) {
                case "iso": if (n.size() > 5) { c.x0 = n.get(2).intValue(); c.z0 = n.get(3).intValue(); c.x1 = n.get(4).intValue(); c.z1 = n.get(5).intValue(); } if (n.size() > 6) { c.y1 = n.get(6).intValue(); c.corte = true; } iso(c, n.get(0).intValue(), n.get(1), arq); break;
                case "topo": if (n.size() > 1) { c.y1 = n.get(1).intValue(); c.corte = true; } if (n.size() > 5) { c.x0 = n.get(2).intValue(); c.z0 = n.get(3).intValue(); c.x1 = n.get(4).intValue(); c.z1 = n.get(5).intValue(); } topo(c, n.get(0), arq); break;
                case "olho": c.perto = true; olho(c, new double[]{n.get(0), n.get(1), n.get(2)}, new double[]{n.get(3), n.get(4), n.get(5)}, n.size() > 6 ? n.get(6) : 75, n.size() > 7 ? n.get(7).intValue() : 1600, n.size() > 8 ? n.get(8).intValue() : 900, arq); break;
                default: System.out.println("cena desconhecida: " + l); continue;
            }
            System.out.println(q[0] + " em " + (System.currentTimeMillis() - t) + " ms");
        }
    }
}
