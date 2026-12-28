package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.tiers.ToolRules.Heat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The powers of the tools that dig, on the server. A block in protected land or in somebody's colony never gets here: it was not broken. */
public final class MiningPowers {
    /** What nothing destroys once it is on the ground: neither fire, lava, cactus nor explosion. */
    public static final TagKey<Item> LASTING = ItemTags.create(TierContent.id("indestrutivel"));
    /** On the player, how much faster the hot engine digs. The game tells it to everyone nearby, and the embers of the tool follow it. */
    public static final ResourceLocation ENGINE = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "motor");

    private static final int COOLING_STEP = 4;
    /** Ticks before the next change, so that holding the button does not run through all of them. */
    private static final int SWITCH_PAUSE = 6;
    private static final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> FURNACE = RecipeManager.createCheck(RecipeType.SMELTING);
    private static final Map<UUID, Heat> HEAT = new HashMap<>();

    private MiningPowers() {}

    @SubscribeEvent
    public static void onInvulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof ItemEntity item && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && item.getItem().is(LASTING)) event.setInvulnerable(true);
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!player.isSecondaryUseActive() || TierContent.metalOf(stack.getItem()) == null) return;
        // The copy keeps the client from guessing: it waits for the server's answer.
        Component text = ToolMode.next(player.level().isClientSide ? stack.copy() : stack);
        if (text == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        if (player.level().isClientSide) return;
        player.getCooldowns().addCooldown(stack.getItem(), SWITCH_PAUSE);
        player.displayClientMessage(text, true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.5F, 1.4F);
    }

    // --- drops ---

    /** Late: Fortune and whatever else adds to the drops comes first. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(BlockDropsEvent event) {
        if (event.getState().is(Tags.Blocks.ORES) && ToolMode.smelts(event.getTool())) smelt(event);
        if (event.getDroppedExperience() > 0 && ToolPower.WISDOM.in(event.getTool())) event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * BridgeConfig.TOOLS.moreExperience.get()));
    }

    /** Last of all: whatever drops, comes. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDropped(BlockDropsEvent event) {
        if (event.getBreaker() instanceof ServerPlayer player && !player.isFakePlayer() && ToolPower.MAGNET.in(event.getTool())) AreaMining.pull(event, player);
    }

    /** With Silk Touch the ore is wanted whole. */
    private static void smelt(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        if (event.getTool().getEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH)) > 0) return;
        List<ItemEntity> more = new ArrayList<>();
        float experience = 0;
        boolean melted = false;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack raw = drop.getItem();
            SingleRecipeInput input = new SingleRecipeInput(raw);
            RecipeHolder<SmeltingRecipe> recipe = FURNACE.getRecipeFor(input, level).orElse(null);
            if (recipe == null) continue;
            ItemStack made = recipe.value().assemble(input, level.registryAccess());
            if (made.isEmpty()) continue;
            int count = made.getCount() * raw.getCount(), most = made.getMaxStackSize();
            experience += recipe.value().getExperience() * raw.getCount();
            drop.setItem(made.copyWithCount(Math.min(count, most)));
            for (int left = count - most; left > 0; left -= most) {
                ItemEntity other = new ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(), made.copyWithCount(Math.min(left, most)));
                other.setDefaultPickUpDelay();
                more.add(other);
            }
            melted = true;
        }
        if (!melted) return;
        event.getDrops().addAll(more);
        // As a furnace does, the fraction of a point is a chance of one more.
        int whole = (int) experience;
        event.setDroppedExperience(event.getDroppedExperience() + whole + (level.random.nextFloat() < experience - whole ? 1 : 0));
        // One flame for the whole area, and not one for each ore in it.
        if (AreaMining.isRunning()) return;
        BlockPos pos = event.getPos();
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.01);
    }

    // --- engine ---

    /** Last of all, so that a block somebody protects does not count. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || player.isFakePlayer()) return;
        ItemStack tool = player.getMainHandItem();
        BlockState state = event.getState();
        OreSense.gone(player, event.getPos());
        if (TierContent.metalOf(tool.getItem()) == null || state.getDestroySpeed(event.getLevel(), event.getPos()) <= 0 || tool.getDestroySpeed(state) <= 1) return;
        if (ToolPower.ENGINE.in(tool)) {
            Heat heat = HEAT.computeIfAbsent(player.getUUID(), id -> new Heat());
            if (heat.broke(player.level().getGameTime(), BridgeConfig.TOOLS.engineBlocks.get())) run(player, heat.level());
        }
        if (state.is(Tags.Blocks.ORES) && ToolPower.SENSE.in(tool)) OreSense.broke(player, event.getPos(), state);
        if (!AreaMining.isRunning()) AreaMining.broke(player, event.getPos(), state, tool);
    }

    @SubscribeEvent
    public static void onDig(PlayerEvent.BreakSpeed event) {
        if (HEAT.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) return;
        Heat heat = HEAT.get(player.getUUID());
        if (heat != null) heat.digs(player.level().getGameTime());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AreaMining.tick(player);
        OreSense.tick(player);
        cool(player);
    }

    private static void cool(ServerPlayer player) {
        if (HEAT.isEmpty()) return;
        Heat heat = HEAT.get(player.getUUID());
        if (heat == null) return;
        long now = player.level().getGameTime();
        if (!ToolPower.ENGINE.in(player.getMainHandItem())) stop(player);
        else if (now % COOLING_STEP == 0 && heat.rests(now, BridgeConfig.TOOLS.engineRest.get(), COOLING_STEP)) {
            if (heat.level() <= 0) stop(player);
            else run(player, heat.level());
        }
    }

    private static void run(ServerPlayer player, float level) {
        AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(ENGINE, level * BridgeConfig.TOOLS.engineLimit.get(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private static void stop(ServerPlayer player) {
        HEAT.remove(player.getUUID());
        AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (speed != null) speed.removeModifier(ENGINE);
    }

    // --- nothing is kept of who left ---

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        AreaMining.forget(event.getEntity().getUUID());
        OreSense.forget(event.getEntity().getUUID());
        HEAT.remove(event.getEntity().getUUID());
    }

    /** The one who comes back from death is another body, without the engine's speed. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        HEAT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AreaMining.clear();
        OreSense.clear();
        HEAT.clear();
    }
}
