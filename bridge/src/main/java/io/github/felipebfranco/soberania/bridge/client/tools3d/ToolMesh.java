package io.github.felipebfranco.soberania.bridge.client.tools3d;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A weapon as {@code arte/armas3d/gerar.py} wrote it: pieces that move whole, made of four-cornered faces. Drawn on the render thread only. */
final class ToolMesh {
    private static final int LIT = 1, GLOWS = 2, SWEPT = 4;
    /** x, y, z, u, v. */
    private static final int CORNER = 5;
    private static final Matrix4f PLACE = new Matrix4f();
    private static final Matrix3f TURN = new Matrix3f();
    private static final Vector3f AT = new Vector3f(), NORMAL = new Vector3f();

    /** corners: 4 per face; normals: 3 numbers per face. */
    private record Piece(ToolMotion motion, float[] corners, float[] normals, byte[] marks) {}

    private final ToolLight light;
    private final Piece[] pieces;

    private ToolMesh(ToolLight light, Piece[] pieces) {
        this.light = light;
        this.pieces = pieces;
    }

    /** One moment of a weapon. */
    record Moment(boolean moves, long tick, float partial, float blow, float heat) {
        /** A hot engine keeps the weapon part way open, and the light inside shows. */
        private static final float HOT_OPENS = 0.7F;
        static final Moment STILL = new Moment(false, 0, 0, 0, 0);

        float open() {
            return Math.max(blow, HOT_OPENS * heat);
        }
    }

    void body(PoseStack.Pose pose, VertexConsumer out, Moment moment, int lightmap, int overlay) {
        draw(pose, out, moment, lightmap, overlay, false);
    }

    /** Only the faces that give light, to be added over the body. */
    void glow(PoseStack.Pose pose, VertexConsumer out, Moment moment) {
        draw(pose, out, moment, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, true);
    }

    private void draw(PoseStack.Pose pose, VertexConsumer out, Moment moment, int lightmap, int overlay, boolean glowing) {
        for (Piece piece : pieces) {
            piece.motion.at(moment.tick, moment.partial, moment.open(), PLACE).mulLocal(pose.pose());
            PLACE.normal(TURN);
            float[] c = piece.corners;
            for (int face = 0; face < piece.marks.length; face++) {
                int marks = piece.marks[face];
                if (glowing && (marks & GLOWS) == 0) continue;
                NORMAL.set(piece.normals[face * 3], piece.normals[face * 3 + 1], piece.normals[face * 3 + 2]).mul(TURN).normalize();
                int shine = (marks & LIT) != 0 ? LightTexture.FULL_BRIGHT : lightmap;
                for (int i = face * 4 * CORNER, end = i + 4 * CORNER; i < end; i += CORNER) {
                    AT.set(c[i], c[i + 1], c[i + 2]).mulPosition(PLACE);
                    int color = glowing ? grey(strength((marks & SWEPT) != 0, c[i + 1] + piece.motion.pivot()[1], moment)) : -1;
                    out.addVertex(AT.x, AT.y, AT.z, color, c[i + 3], c[i + 4], overlay, shine, NORMAL.x, NORMAL.y, NORMAL.z);
                }
            }
        }
    }

    private float strength(boolean swept, float height, Moment moment) {
        if (!moment.moves) return swept ? ToolLight.SWEEP_REST : ToolLight.STILL;
        float cold = swept ? ToolLight.sweep(height, moment.tick, moment.partial, moment.blow) : light.at(height, moment.tick, moment.partial, moment.blow);
        return cold + moment.heat * (1 - cold);
    }

    private static int grey(float strength) {
        int level = Math.clamp((int) (strength * 255), 0, 255);
        return FastColor.ARGB32.color(255, level, level, level);
    }

    static ToolMesh of(JsonObject file) {
        float width = file.getAsJsonArray("textura").get(0).getAsFloat() * 100, height = file.getAsJsonArray("textura").get(1).getAsFloat() * 100;
        ToolLight light = switch (file.get("luz").getAsString()) {
            case "brasa" -> ToolLight.EMBER;
            case "veio" -> ToolLight.VEIN;
            default -> ToolLight.SUN;
        };
        JsonArray parts = file.getAsJsonArray("partes");
        Piece[] pieces = new Piece[parts.size()];
        for (int i = 0; i < pieces.length; i++) pieces[i] = piece(parts.get(i).getAsJsonObject(), width, height);
        return new ToolMesh(light, pieces);
    }

    private static Piece piece(JsonObject part, float width, float height) {
        JsonArray numbers = part.getAsJsonArray("faces");
        int faces = numbers.size() / (4 * CORNER + 4), next = 0;
        float[] corners = new float[faces * 4 * CORNER], normals = new float[faces * 3];
        byte[] marks = new byte[faces];
        for (int face = 0; face < faces; face++) {
            for (int i = 0; i < 4 * CORNER; i++) {
                float number = numbers.get(next++).getAsFloat();
                corners[face * 4 * CORNER + i] = number / (i % CORNER == 3 ? width : i % CORNER == 4 ? height : 100);
            }
            for (int i = 0; i < 3; i++) normals[face * 3 + i] = numbers.get(next++).getAsFloat() / 1000;
            marks[face] = numbers.get(next++).getAsByte();
        }
        return new Piece(motion(part), corners, normals, marks);
    }

    private static ToolMotion motion(JsonObject part) {
        JsonArray bob = part.getAsJsonArray("boia"), spin = part.getAsJsonArray("gira"), sway = part.getAsJsonArray("vira"), tilt = part.getAsJsonArray("tomba");
        return new ToolMotion(three(part.getAsJsonArray("pivo")), three(bob == null ? null : bob.get(0).getAsJsonArray()), bob == null ? 0 : bob.get(1).getAsInt(), bob == null ? 0 : bob.get(2).getAsFloat(),
            three(part.getAsJsonArray("abre")), axis(spin), spin == null ? 0 : spin.get(1).getAsInt(),
            axis(sway), sway == null ? 0 : sway.get(1).getAsFloat(), sway == null ? 0 : sway.get(2).getAsFloat(), sway == null ? 0 : sway.get(3).getAsInt(),
            axis(tilt), tilt == null ? 0 : tilt.get(1).getAsFloat());
    }

    private static int axis(JsonArray movement) {
        return movement == null ? 0 : "xyz".indexOf(movement.get(0).getAsString());
    }

    private static float[] three(JsonArray array) {
        return array == null ? new float[3] : new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }
}
