package io.github.felipebfranco.soberania.bridge.client.armor3d;

import io.github.felipebfranco.soberania.bridge.client.armor3d.ArmorShape.Piece;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** How each part moves, on top of the limb that carries it. Nothing here touches the limbs. */
final class ArmorMotion {
    /** How much of the turn of the arm the shoulder follows, so that a raised arm does not put the metal inside the head. */
    private static final float SHOULDER = 0.4F;
    private static final float TURN = Mth.TWO_PI;

    /**
     * The wearer in this frame. Every strength goes from 0 to 1.
     *
     * @param age    in ticks
     * @param run    how fast it walks
     * @param strike how far into a blow
     * @param air    off the ground
     * @param glide  stretched in the air or in the water
     * @param surge  the special state
     * @param free   nothing on the back that needs the room
     */
    record Moment(float age, float run, float strike, float air, float glide, float surge, boolean free) {
        static final Moment STILL = new Moment(0, 0, 0, 0, 0, 0, true);
    }

    private ArmorMotion() {}

    static void pose(Piece piece, HumanoidModel<?> body, Moment now) {
        ModelPart part = piece.part();
        part.loadPose(piece.rest());
        part.visible = true;
        float slow = Mth.sin(now.age * 0.07F + piece.phase() * TURN);
        switch (piece.move()) {
            case NONE -> {}
            // Chimneys and the core of the crystals: they tremble when the pressure is up.
            case COSTAS -> {
                part.visible = now.free;
                part.y += 0.12F * slow - 0.25F * now.surge * Math.abs(Mth.sin(now.age * 1.3F + piece.index()));
            }
            // The plates slide apart, one after the other.
            case OMBRO -> {
                follow(part, arm(piece, body));
                float open = Math.max(now.strike * 0.7F, now.surge) * (3 - piece.index());
                part.x += piece.side() * open * 0.35F;
                part.zRot -= piece.side() * (open * 0.05F + 0.015F * slow);
            }
            // The plates of the skirt hang from the hip instead of following the thigh all the way.
            case SAIA -> {
                float leg = leg(piece, body).xRot;
                if (piece.index() == 0) part.xRot -= Math.max(0, leg) * 0.55F;
                else if (piece.index() == 2) part.xRot -= Math.min(0, leg) * 0.55F;
                else part.zRot -= piece.side() * (0.05F * now.run + 0.12F * now.air + 0.015F * slow);
            }
            // Loose crystals breathe, and jump out with the blow.
            case BRILHO -> along(part, -0.18F * slow - 0.9F * now.strike - 0.8F * now.surge * (1 + 0.5F * Mth.sin(now.age * 0.5F + piece.index() * 2)));
            case ORBITA -> {
                part.visible = now.free;
                orbit(piece, part, now, slow);
            }
            case FRENTE -> {
                float ahead = Math.min(body.rightLeg.xRot, body.leftLeg.xRot);
                part.xRot = Math.min(piece.rest().xRot, Math.max(ahead - body.body.xRot, -1.5F)) + 0.03F * slow * (1 - now.glide);
            }
            case CAUDA -> {
                float behind = Math.max(body.rightLeg.xRot, body.leftLeg.xRot), sits = body.riding ? 0.9F : 0;
                part.xRot += (piece.index() == 0 ? 0.35F * now.run + sits + Math.max(0, behind) * 0.4F : 0.25F * now.run - sits * 0.3F) + 0.04F * slow - 0.2F * now.glide;
                if (piece.index() == 1) part.zRot -= Math.signum(piece.rest().x) * (0.06F * now.run + 0.02F * slow);
            }
            case HALO -> {
                part.visible = now.free || body.head.xRot > -0.6F;
                float grown = 1 + 0.45F * now.surge;
                part.zRot += now.age * (0.012F + 0.03F * now.surge);
                part.xScale = part.yScale = grown;
                part.y -= 2 * now.surge;
            }
            case MANTO -> {
                part.visible = now.free;
                float sits = body.riding ? 0.5F : 0;
                part.xRot += (piece.index() == 0 ? 0.75F * now.run + 0.35F * now.air + sits : 0.3F * now.run + 0.2F * now.air) * (1 - 0.8F * now.glide) + 0.035F * slow + 0.12F * now.surge * Mth.sin(now.age * 0.35F - piece.index());
            }
            case ASA -> {
                boolean shoulder = piece.limb().endsWith("arm");
                if (shoulder) follow(part, arm(piece, body));
                float spread = Math.max(now.air * 0.8F, now.surge), beat = now.air * Mth.sin(now.age * 0.35F - piece.index() * 0.4F);
                // The upper feathers open more.
                part.zRot -= piece.side() * ((shoulder ? 0.09F : 0.12F) * (3 - piece.index()) * spread - 0.12F * (1 - spread) * 0.4F + 0.08F * beat + 0.012F * slow);
                part.yRot += piece.side() * (0.35F * now.glide - 0.12F * spread);
                part.xScale = 1 + 0.35F * now.surge;
            }
        }
    }

    /** The crystals of the back: at rest they float; in the special state the whole fan turns around the core. */
    private static void orbit(Piece piece, ModelPart part, Moment now, float slow) {
        float cx = 0, cy = 4, dx = piece.rest().x - cx, dy = piece.rest().y - cy;
        float far = 1 + 0.05F * slow + 0.3F * now.strike + 0.45F * now.surge, turn = now.surge * now.age * 0.22F + 0.05F * Mth.sin(now.age * 0.03F + piece.index());
        float cos = Mth.cos(turn), sin = Mth.sin(turn);
        part.x = cx + (dx * cos - dy * sin) * far;
        part.y = cy + (dx * sin + dy * cos) * far;
        part.z += 0.4F * slow + now.surge;
        part.zRot += turn;
    }

    /** Along the length of the part, towards its tip when it is negative. */
    private static void along(ModelPart part, float by) {
        Vector3f way = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).transform(new Vector3f(0, by, 0));
        part.x += way.x;
        part.y += way.y;
        part.z += way.z;
    }

    /** Turns it back by what it does not follow of the limb. */
    private static void follow(ModelPart part, ModelPart limb) {
        Quaternionf back = new Quaternionf().rotationZYX(limb.zRot, limb.yRot, limb.xRot).conjugate().mul(new Quaternionf().rotationZYX(limb.zRot * SHOULDER, limb.yRot * SHOULDER, limb.xRot * SHOULDER));
        Vector3f at = back.transform(new Vector3f(part.x, part.y, part.z));
        Vector3f turn = back.mul(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)).getEulerAnglesZYX(new Vector3f());
        part.setPos(at.x, at.y, at.z);
        part.setRotation(turn.x, turn.y, turn.z);
    }

    private static ModelPart arm(Piece piece, HumanoidModel<?> body) {
        return piece.side() > 0 ? body.leftArm : body.rightArm;
    }

    private static ModelPart leg(Piece piece, HumanoidModel<?> body) {
        return piece.side() > 0 ? body.leftLeg : body.rightLeg;
    }

    /** How strong the light of a part is, from the way its metal lives. */
    static float light(int metal, float phase, Moment now) {
        float normal = switch (metal) {
            // Embers: slow and never quite even.
            case 0 -> 0.72F + 0.2F * Mth.sin(now.age * 0.06F + phase * 5) + 0.08F * Mth.sin(now.age * 0.17F + phase * 11);
            // Mana leaves the heart and runs to the tips.
            case 1 -> 0.68F + 0.32F * wave(now.age / 46 - phase, 0.35F);
            // A ray of sun goes over the whole of it from time to time.
            default -> 0.74F + 0.26F * wave(now.age / 80 - phase * 0.6F, 0.18F);
        };
        float hot = 0.92F + 0.08F * Mth.sin(now.age * 0.9F + phase * 9);
        return Mth.clamp(Mth.lerp(now.surge, normal, hot), 0, 1);
    }

    private static float wave(float at, float wide) {
        float off = Math.abs(Mth.frac(at) - 0.5F);
        return off > wide ? 0 : 0.5F + 0.5F * Mth.cos(off / wide * Mth.PI);
    }
}
