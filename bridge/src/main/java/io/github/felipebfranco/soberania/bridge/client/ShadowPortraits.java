package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.LegionPayload.Creature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Draws any creature of any mod inside a box of the screen. It is a stand-in that never joins the world. A kind that cannot be created or
 * drawn is remembered, and shows its egg instead.
 */
final class ShadowPortraits {
    /** Making one may load models and textures: a few for each frame, and the screen never stops. */
    private static final int NEW_EACH_FRAME = 2;
    private static final int KEPT = 512;
    /** So small, the dark ones need more light than they have. */
    private static final float BUST_LIGHT = 1.35F;

    /** Two of the same kind may look different. */
    private record Look(ResourceLocation id, CompoundTag look) {}

    private static final Map<Look, LivingEntity> STAND_INS = new HashMap<>();
    /** The same ones by the very object the server's packet left here, so that nothing is compared on every frame. */
    private static final Map<Creature, LivingEntity> AT_HAND = new IdentityHashMap<>();
    private static final Set<ResourceLocation> BROKEN = new HashSet<>();
    /** Apart from the game's own, so that one that fails halfway ruins nothing else. */
    private static MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(new ByteBufferBuilder(1536));
    private static int budget;

    private ShadowPortraits() {}

    static void clear() {
        STAND_INS.clear();
        AT_HAND.clear();
        BROKEN.clear();
    }

    static void newFrame() {
        budget = NEW_EACH_FRAME;
        if (AT_HAND.size() > KEPT || STAND_INS.size() > KEPT) {
            STAND_INS.clear();
            AT_HAND.clear();
        }
    }

    /**
     * @param turn  degrees away from facing the viewer
     * @param light from 0, only a dark shape, to 1
     */
    static void draw(GuiGraphics graphics, Creature creature, int x0, int y0, int x1, int y1, float turn, float light) {
        draw(graphics, creature, x0, y0, x1, y1, x1, turn, light, light, light, false);
    }

    /**
     * From the chest up, for who is tall, so that the face is seen even in a tiny box. What is drawn later goes over it.
     *
     * @param cutAt what is to the right of this is not seen
     * @param color the light on it
     */
    static void drawBust(GuiGraphics graphics, Creature creature, int x0, int y0, int x1, int y1, int cutAt, int color) {
        draw(graphics, creature, x0, y0, x1, y1, Math.min(x1, cutAt), 28, (color >> 16 & 255) * BUST_LIGHT / 255, (color >> 8 & 255) * BUST_LIGHT / 255, (color & 255) * BUST_LIGHT / 255, true);
    }

    private static void draw(GuiGraphics graphics, Creature creature, int x0, int y0, int x1, int y1, int cutAt, float turn, float red, float green, float blue, boolean bust) {
        if (cutAt <= x0 || x1 - x0 < 4 || y1 - y0 < 4) return;
        LivingEntity standIn = standIn(creature);
        if (standIn == null) {
            if (BROKEN.contains(creature.id()) && cutAt == x1) drawIcon(graphics, creature, x0, y0, x1, y1);
            return;
        }
        graphics.flush();
        graphics.enableScissor(x0, y0, cutAt, y1);
        RenderSystem.setShaderColor(red, green, blue, 1);
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        try {
            pose(standIn, turn);
            float wide = Math.max(0.4F, standIn.getBbWidth() * 1.25F), tall = Math.max(0.4F, standIn.getBbHeight() * 1.15F);
            float scale = Math.min((x1 - x0) / wide, (y1 - y0) / tall), feet = y1 - (y1 - y0) * 0.06F;
            if (bust) {
                float side = Math.max(Math.max(0.5F, standIn.getBbWidth() * 1.35F), standIn.getBbHeight() * 0.45F);
                scale = Math.max(x1 - x0, y1 - y0) / side;
                float over = standIn.getBbHeight() * 1.05F * scale - (y1 - y0);
                // Whoever fits whole stands on the ground; the others lose their legs.
                feet = over > 0 ? y1 + over : feet;
            }
            PoseStack pose = new PoseStack();
            pose.mulPose(graphics.pose().last().pose());
            pose.translate((x0 + x1) / 2F, feet, 50);
            pose.scale(scale, scale, -scale);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.mulPose(Axis.XP.rotationDegrees(-8));
            Lighting.setupForEntityInInventory();
            dispatcher.setRenderShadow(false);
            RenderSystem.runAsFancy(() -> dispatcher.render(standIn, 0, 0, 0, 0, 1, pose, buffers, LightTexture.FULL_BRIGHT));
            buffers.endBatch();
            if (bust) RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        } catch (Throwable error) {
            markBroken(creature.id(), error);
            buffers = MultiBufferSource.immediate(new ByteBufferBuilder(1536));
        } finally {
            dispatcher.setRenderShadow(true);
            Lighting.setupFor3DItems();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            graphics.disableScissor();
        }
    }

    private static void pose(LivingEntity standIn, float turn) {
        float yaw = 180 + turn;
        standIn.setYRot(yaw);
        standIn.yRotO = yaw;
        standIn.yBodyRot = yaw;
        standIn.yBodyRotO = yaw;
        standIn.yHeadRot = yaw;
        standIn.yHeadRotO = yaw;
        standIn.setXRot(0);
        standIn.xRotO = 0;
        standIn.tickCount = ClientLegion.clock();
    }

    private static void drawIcon(GuiGraphics graphics, Creature creature, int x0, int y0, int x1, int y1) {
        SpawnEggItem egg = BuiltInRegistries.ENTITY_TYPE.getOptional(creature.id()).map(SpawnEggItem::byId).orElse(null);
        int x = (x0 + x1) / 2, y = (y0 + y1) / 2;
        if (egg != null) graphics.renderItem(new ItemStack(egg), x - 8, y - 8);
        else graphics.drawCenteredString(Minecraft.getInstance().font, "?", x, y - 4, 0xFFB06BFF);
    }

    @Nullable
    private static LivingEntity standIn(Creature creature) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || BROKEN.contains(creature.id())) return null;
        LivingEntity known = AT_HAND.get(creature);
        if (known != null && known.level() == minecraft.level) return known;
        Look look = new Look(creature.id(), creature.look());
        known = STAND_INS.get(look);
        if (known != null && known.level() == minecraft.level) {
            AT_HAND.put(creature, known);
            return known;
        }
        if (budget <= 0) return null;
        budget--;
        try {
            if (!(BuiltInRegistries.ENTITY_TYPE.getOptional(creature.id()).map(type -> type.create(minecraft.level)).orElse(null) instanceof LivingEntity made)) {
                throw new IllegalStateException("tipo sem entidade viva");
            }
            if (!creature.look().isEmpty()) made.load(creature.look().copy());
            if (minecraft.player != null) made.setPos(minecraft.player.position());
            STAND_INS.put(look, made);
            AT_HAND.put(creature, made);
            return made;
        } catch (Throwable error) {
            markBroken(creature.id(), error);
            return null;
        }
    }

    private static void markBroken(ResourceLocation id, Throwable error) {
        if (BROKEN.add(id)) SoberaniaBridge.LOG.warn("Não deu para desenhar a sombra de {} na tela", id, error);
    }
}
