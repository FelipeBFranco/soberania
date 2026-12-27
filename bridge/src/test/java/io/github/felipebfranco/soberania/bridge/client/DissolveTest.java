package io.github.felipebfranco.soberania.bridge.client;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** A creature coming apart, without the game: nothing is left below the cut, nothing is lost above it, and it is purple whatever it was. */
public final class DissolveTest {
    private static final float RIM = 0.14F;
    /** The shades of brilho_da_barreira.png. */
    private static final int[] SHINE = {130, 155, 195, 255};
    private static int checks;

    public static void main(String[] args) {
        cuts();
        colors();
        System.out.println("Dissolução: " + checks + " verificações, todas certas.");
    }

    private static Dissolve.Corner corner(float x, float height) {
        return new Dissolve.Corner(x, height, 0, height, 0xFFFFFFFF, x, height, 0, 0, 0, 0, 1);
    }

    /** A face two wide and three tall, its lower edge at a height. */
    private static Dissolve.Corner[] face(float low) {
        return new Dissolve.Corner[] {corner(0, low), corner(2, low), corner(2, low + 3), corner(0, low + 3)};
    }

    private static void cuts() {
        for (float low = -4; low <= 1; low += 0.05F) check(Math.abs(area(face(low)) - 2 * Math.clamp(low + 3, 0, 3)) < 1.0E-3, "a face cortada em " + low);
        // Leaning, so that it is cut into three and into five corners.
        Dissolve.Corner[] leaning = {corner(0, -1), corner(1, 0.05F), corner(0, 1), corner(-1, 0.05F)};
        check(area(leaning) > 0.9 && area(leaning) < 1.1, "a face de quina: " + area(leaning));
        Dissolve.Corner middle = corner(0, -1).towards(corner(0, 3), 0.25F);
        check(Math.abs(middle.height()) < 1.0E-6 && Math.abs(middle.v()) < 1.0E-6, "a textura vai junto com o corte");
    }

    private static double area(Dissolve.Corner[] face) {
        List<Dissolve.Corner> out = new ArrayList<>();
        Dissolve.cut(face, RIM, out::add);
        check(out.size() % 4 == 0, "de quatro em quatro");
        double all = 0;
        for (int i = 0; i < out.size(); i += 4) {
            double twice = 0;
            boolean below = false, above = false;
            for (int j = 0; j < 4; j++) {
                Dissolve.Corner a = out.get(i + j), b = out.get(i + (j + 1) % 4);
                twice += a.x() * b.y() - b.x() * a.y();
                check(a.height() >= -1.0E-5, "nada fica embaixo do corte");
                below |= a.height() < RIM - 1.0E-4;
                above |= a.height() > RIM + 1.0E-4;
            }
            check(!(below && above), "o dourado não sobe pela face");
            all += Math.abs(twice) / 2;
        }
        return all;
    }

    private static void colors() {
        int[] creatures = {0x5A8C50, 0x961E14, 0x50DCD2, 0x00AFAF, 0xF0F0F0, 0x101010, 0x3A5BD0, 0xD8B040, 0x707070};
        for (int own : creatures) {
            for (int shine : SHINE) {
                int gray = 0xFF000000 | shine << 16 | shine << 8 | shine;
                float[] body = seen(own, gray, 2), edge = seen(own, gray, 0);
                check(body[0] >= 252 && body[0] <= 312, String.format("%06X devia ficar roxo, e ficou com matiz %.0f", own, body[0]));
                check(body[1] > 0.45 && body[2] > 0.4, String.format("%06X ficou apagado ou branco: %.2f %.2f", own, body[1], body[2]));
                check(edge[0] >= 20 && edge[0] <= 62, String.format("%06X devia ter borda dourada, e ficou com matiz %.0f", own, edge[0]));
            }
        }
        check(Dissolve.body(0xFF5A8C50, 5, RIM, 0) == 0xFF5A8C50 && Dissolve.glow(5, RIM, 0) == 0xFF000000, "antes do clarão, a criatura é ela mesma");
    }

    /** As the shaders do it: the texture times the color, and then the light on top. Hue, saturation and brightness. */
    private static float[] seen(int own, int gray, float height) {
        int body = Dissolve.times(0xFF000000 | own, Dissolve.body(0xFFFFFFFF, height, RIM, 1)), light = Dissolve.times(gray, Dissolve.glow(height, RIM, 1));
        float[] hsb = Color.RGBtoHSB(sum(body, light, 16), sum(body, light, 8), sum(body, light, 0), null);
        hsb[0] *= 360;
        return hsb;
    }

    private static int sum(int a, int b, int shift) {
        return Math.min(255, (a >> shift & 255) + (b >> shift & 255));
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
