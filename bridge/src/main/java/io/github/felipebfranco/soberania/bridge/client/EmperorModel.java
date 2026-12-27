package io.github.felipebfranco.soberania.bridge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The emperor on his seat: legs crossed, chin on one hand. The person is whatever skin he wears, both layers, wide or slim; the armour is only
 * laid over it, his weapon floats beside the throne ({@link Disassembler}), and the wheel of the dharma turns slowly above. Shape, pose and textures come from {@code tools/capital/imperador.py}.
 * Only the head moves, and very little: the hand holds it.
 */
final class EmperorModel {
    private static final ModelLayerLocation ARMOUR = layer("armadura");
    private static final ModelLayerLocation WIDE = layer("pessoa");
    private static final ModelLayerLocation SLIM = layer("pessoa_magra");

    private static final String FILE = "/assets/soberania_bridge/models/entity/imperador.json";
    private static final ResourceLocation TEXTURE = texture("imperador");
    private static final ResourceLocation GLOW = texture("imperador_brilho");
    private static final String BODY = "corpo";
    private static final String HEAD = "cabeca";
    static final String WEAPON = "arma";
    /** The core of the weapon, whose light swells and fades. */
    static final String CORE = "pulso";
    /** The mana of its blade, in pieces numbered in the order it runs through them. */
    static final String MANA = "energia";
    private static final int SKIN_SIZE = 64;
    /** How much of a turn towards someone the head follows, and at most how far, in degrees. */
    private static final float FOLLOW = 0.12F;
    private static final float FOLLOW_MOST = 5;

    static final Disassembler DISASSEMBLER = Disassembler.of(read().getAsJsonObject("weapon"));

    private final float scale = read().get("scale").getAsFloat();
    private final ModelPart armour;
    private final ModelPart weapon;
    private final ModelPart core;
    private final ModelPart mana;
    private final List<ModelPart> manaPieces;
    private final ModelPart wide;
    private final ModelPart slim;
    private final ModelPart head;
    private final PartPose headAtRest;
    private final ModelPart face;
    private final ModelPart hair;
    private final DharmaWheelModel wheel;

    EmperorModel(EntityRendererProvider.Context context) {
        ModelPart root = context.bakeLayer(ARMOUR);
        armour = root.getChild(BODY);
        weapon = root.getChild(WEAPON);
        core = root.getChild(CORE);
        mana = root.getChild(MANA);
        manaPieces = pieces(mana);
        head = root.getChild(HEAD);
        headAtRest = head.storePose();
        wide = context.bakeLayer(WIDE);
        slim = context.bakeLayer(SLIM);
        ModelPart person = context.bakeLayer(ModelLayers.PLAYER);
        face = person.getChild("head");
        hair = person.getChild("hat");
        wheel = new DharmaWheelModel(context.bakeLayer(DharmaWheels.MODEL));
    }

    static List<ModelPart> pieces(ModelPart mana) {
        List<ModelPart> pieces = new ArrayList<>();
        for (String name; mana.hasChild(name = "%s_%02d".formatted(MANA, pieces.size())); ) pieces.add(mana.getChild(name));
        return List.copyOf(pieces);
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "imperador"), name);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/entity/" + name + ".png");
    }

    static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ARMOUR, EmperorModel::armour);
        event.registerLayerDefinition(WIDE, () -> person(false));
        event.registerLayerDefinition(SLIM, () -> person(true));
    }

    static LayerDefinition armour() {
        JsonObject file = read();
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild(BODY, CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition weapon = mesh.getRoot().addOrReplaceChild(WEAPON, CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition mana = mesh.getRoot().addOrReplaceChild(MANA, CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition core = mesh.getRoot().addOrReplaceChild(CORE, CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition head = mesh.getRoot().addOrReplaceChild(HEAD, CubeListBuilder.create(), pose(file.getAsJsonObject("head")));
        for (JsonElement element : file.getAsJsonArray("parts")) {
            JsonObject part = element.getAsJsonObject();
            PartDefinition group = switch (part.get("group").getAsString()) {
                case HEAD -> head;
                case WEAPON -> weapon;
                case CORE -> core;
                case MANA -> mana;
                default -> body;
            };
            group.addOrReplaceChild(part.get("name").getAsString(), cubes(part, "boxes", false), pose(part));
        }
        JsonArray size = file.getAsJsonArray("texture");
        return LayerDefinition.create(mesh, size.get(0).getAsInt(), size.get(1).getAsInt());
    }

    /** Body, arms and legs in the same pose, painted by a player's skin. */
    static LayerDefinition person(boolean slim) {
        MeshDefinition mesh = new MeshDefinition();
        for (JsonElement element : read().getAsJsonArray("parts")) {
            JsonObject part = element.getAsJsonObject();
            mesh.getRoot().addOrReplaceChild(part.get("name").getAsString(), cubes(part, "skin", slim), pose(part));
        }
        return LayerDefinition.create(mesh, SKIN_SIZE, SKIN_SIZE);
    }

    private static CubeListBuilder cubes(JsonObject part, String list, boolean slim) {
        CubeListBuilder cubes = CubeListBuilder.create();
        for (JsonElement element : part.getAsJsonArray(list)) {
            JsonObject box = element.getAsJsonObject();
            JsonArray corner = box.getAsJsonArray("uv");
            float[] from = floats(box, "from");
            float[] size = floats(box, "size");
            float narrower = slim && box.get("arm").getAsBoolean() ? 1 : 0;
            CubeDeformation grow = box.has("grow") ? new CubeDeformation(box.get("grow").getAsFloat()) : CubeDeformation.NONE;
            cubes.texOffs(corner.get(0).getAsInt(), corner.get(1).getAsInt())
                .addBox(from[0] + narrower / 2, from[1], from[2], size[0] - narrower, size[1], size[2], grow);
        }
        return cubes;
    }

    private static JsonObject read() {
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(EmperorModel.class.getResourceAsStream(FILE), FILE), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static PartPose pose(JsonObject part) {
        float[] pivot = floats(part, "pivot");
        float[] turn = floats(part, "rotation");
        return PartPose.offsetAndRotation(pivot[0], pivot[1], pivot[2], turn[0] * Mth.DEG_TO_RAD, turn[1] * Mth.DEG_TO_RAD, turn[2] * Mth.DEG_TO_RAD);
    }

    private static float[] floats(JsonObject object, String key) {
        JsonArray array = object.getAsJsonArray(key);
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    /** The pose is at his feet and not turned, as the game hands it to a renderer. */
    void render(SoberaniaNpc npc, ResourceLocation skin, boolean slimArms, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float bodyYaw = Mth.rotLerp(partialTick, npc.yBodyRotO, npc.yBodyRot);
        float turn = Mth.wrapDegrees(Mth.rotLerp(partialTick, npc.yHeadRotO, npc.yHeadRot) - bodyYaw);
        head.loadPose(headAtRest);
        head.yRot += Mth.clamp(turn * FOLLOW, -FOLLOW_MOST, FOLLOW_MOST) * Mth.DEG_TO_RAD;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.501F, 0);

        // The outer layer of a skin may be half transparent, as the game draws it on players.
        RenderType person = RenderType.entityTranslucent(skin);
        (slimArms ? slim : wide).render(pose, buffers.getBuffer(person), light, OverlayTexture.NO_OVERLAY);
        pose.pushPose();
        head.translateAndRotate(pose);
        face.render(pose, buffers.getBuffer(person), light, OverlayTexture.NO_OVERLAY);
        hair.render(pose, buffers.getBuffer(person), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        DISASSEMBLER.pose(weapon, npc.tickCount, partialTick);
        wear(pose, buffers, RenderType.entityCutoutNoCull(TEXTURE), light);
        wear(pose, buffers, RenderType.eyes(GLOW), LightTexture.FULL_BRIGHT);
        core.copyFrom(weapon);
        shine(core, DISASSEMBLER.glow(npc.tickCount, partialTick), pose, buffers);
        mana.copyFrom(weapon);
        pose.pushPose();
        mana.translateAndRotate(pose);
        for (int i = 0; i < manaPieces.size(); i++) shine(manaPieces.get(i), DISASSEMBLER.flow(i, manaPieces.size(), npc.tickCount, partialTick), pose, buffers);
        pose.popPose();

        DharmaWheelLayer.hover(pose, head, npc.tickCount + partialTick);
        turnWheel(npc.tickCount, partialTick, pose, buffers, light);
        pose.popPose();
    }

    /** Only this wheel turns by itself. Those of the players are at rest until they adapt. */
    private void turnWheel(int ticks, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float angle = WheelIdle.angle(ticks, partialTick);
        wheel.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(DharmaWheels.TEXTURE)), angle, light, DharmaWheelLayer.LIT);
        float glow = WheelIdle.glow(ticks, partialTick);
        if (glow > 0) wheel.render(pose, buffers.getBuffer(RenderType.eyes(DharmaWheels.TEXTURE)), angle, LightTexture.FULL_BRIGHT, DharmaWheels.gold(glow));
    }

    /** Never in the dark, and with as much light of its own on top as asked. */
    private static void shine(ModelPart part, float glow, PoseStack pose, MultiBufferSource buffers) {
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        // Added light is as strong as its color.
        int strength = FastColor.as8BitChannel(glow);
        part.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(strength, strength, strength));
    }

    private void wear(PoseStack pose, MultiBufferSource buffers, RenderType type, int light) {
        armour.render(pose, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
        head.render(pose, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
        weapon.render(pose, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
    }
}
