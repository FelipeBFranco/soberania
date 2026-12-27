package io.github.felipebfranco.soberania.bridge.client.tools3d;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.tiers.MiningPowers;
import java.io.IOException;
import java.io.Reader;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the weapons and tools of the kingdom's metals wherever they are not an icon. */
final class ToolRenderer extends BlockEntityWithoutLevelRenderer {
    static final ToolRenderer INSTANCE = new ToolRenderer();

    static final ResourceLocation TEXTURE = texture("armas3d");
    static final RenderType BODY = RenderType.entityCutout(TEXTURE);
    static final RenderType GLOW = RenderType.eyes(texture("armas3d_brilho"));
    @Nullable private static LivingEntity holder;

    private Map<Item, ToolMesh> meshes = Map.of();

    /** The game's own renderers are not needed, and at this point they do not exist yet. */
    private ToolRenderer() {
        super(null, null);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/item/" + name + ".png");
    }

    static void heldBy(@Nullable LivingEntity entity) {
        holder = entity;
    }

    @Override
    public void onResourceManagerReload(ResourceManager resources) {
        Map<Item, ToolMesh> read = new IdentityHashMap<>();
        ToolSetup.eachTool((name, item) -> {
            ResourceLocation file = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "armas3d/" + name + ".json");
            try (Reader reader = resources.openAsReader(file)) {
                read.put(item, ToolMesh.of(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (IOException | RuntimeException e) {
                LogUtils.getLogger().error("Unreadable weapon {}", file, e);
            }
        });
        meshes = read;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        LivingEntity hand = holder;
        holder = null;
        ToolMesh mesh = meshes.get(stack.getItem());
        if (mesh == null) return;
        ToolMesh.Moment moment = moment(stack, hand);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        mesh.body(pose.last(), ItemRenderer.getFoilBufferDirect(buffers, BODY, false, stack.hasFoil()), moment, light, overlay);
        mesh.glow(pose.last(), buffers.getBuffer(GLOW), moment);
        pose.popPose();
    }

    private static ToolMesh.Moment moment(ItemStack stack, @Nullable LivingEntity hand) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || !BridgeConfig.METAL_MOTION.get()) return ToolMesh.Moment.STILL;
        float partial = game.getTimer().getGameTimeDeltaPartialTick(false);
        boolean strikes = hand != null && hand.swinging && ItemStack.isSameItem(hand.getItemInHand(hand.swingingArm), stack);
        return new ToolMesh.Moment(true, game.level.getGameTime(), partial, strikes ? ToolMotion.openness(hand.getAttackAnim(partial)) : 0, heat(stack, hand));
    }

    /** How hot the engine of who digs with it is: see {@link MiningPowers#ENGINE}. */
    private static float heat(ItemStack stack, @Nullable LivingEntity hand) {
        if (!(hand instanceof Player player) || !ItemStack.isSameItem(player.getMainHandItem(), stack)) return 0;
        AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        AttributeModifier engine = speed == null ? null : speed.getModifier(MiningPowers.ENGINE);
        double limit = BridgeConfig.TOOLS.engineLimit.get();
        return engine == null || limit <= 0 ? 0 : (float) Math.clamp(engine.amount() / limit, 0, 1);
    }
}
