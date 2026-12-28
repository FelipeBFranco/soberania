package io.github.felipebfranco.soberania.bridge.fate;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;

import java.util.ArrayList;
import java.util.List;

/** Hold it open: names run past, and the one it stops on is a unique skill the reader did not have. Whatever goes wrong, the book stays. */
public final class FateTome extends Item {
    private static final int OPENING = 50, FLIP = 4;
    private static final String TURNED_DOWN = "destino_recusadas";

    public FateTome(Properties properties) {
        super(properties);
    }

    /** Dropped, it lies there until someone picks it up. The copy that only flies into the player when an item is given still goes away: nobody can pick that one up. */
    @SubscribeEvent
    public static void onExpire(ItemExpireEvent event) {
        ItemEntity dropped = event.getEntity();
        if (dropped.getItem().getItem() instanceof FateTome && !dropped.hasPickUpDelay()) dropped.setUnlimitedLifetime();
    }

    /** @return true, after telling the player, when this is a tome and there is nowhere to put it */
    public static boolean hasNoRoom(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof FateTome)) return false;
        Inventory bag = player.getInventory();
        if (bag.getFreeSlot() >= 0 || bag.getSlotWithRemainingSpace(stack) >= 0) return false;
        player.displayClientMessage(Component.translatable("item.soberania.grimorio_do_destino.sem_espaco").withStyle(ChatFormatting.RED), false);
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return OPENING;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer reader && Fate.candidates(reader, turnedDown(stack)).isEmpty()) {
            reader.displayClientMessage(Component.translatable("item.soberania.grimorio_do_destino.nada").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof ServerPlayer player) || remaining % FLIP != 0) return;
        List<String> names = Fate.candidates(player, turnedDown(stack));
        String passing = FateDraw.draw(names, player.getRandom()::nextInt);
        if (passing == null) return;
        float opened = 1 - remaining / (float) OPENING;
        player.displayClientMessage(Fate.name(passing).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 0.8F + opened);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 0.6F + opened);
        player.serverLevel().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getEyeY() + 0.4, player.getZ(), 12, 0.5, 0.4, 0.5, 0.6);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) open(player, stack);
        return stack;
    }

    /** @return the id of the skill that was given, or null when nothing was and the book is still whole */
    static String open(ServerPlayer player, ItemStack stack) {
        List<String> turnedDown = turnedDown(stack);
        String drawn = FateDraw.draw(Fate.payable(player, Fate.candidates(player, turnedDown)), player.getRandom()::nextInt);
        if (drawn == null) {
            player.displayClientMessage(Component.translatable("item.soberania.grimorio_do_destino.nada").withStyle(ChatFormatting.GRAY), true);
            return null;
        }
        Fate.Outcome outcome = Fate.grant(player, drawn);
        if (!outcome.given()) {
            if (!outcome.passing()) {
                turnedDown.add(drawn);
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> write(tag, turnedDown));
            }
            player.getCooldowns().addCooldown(stack.getItem(), 200);
            player.displayClientMessage(Component.translatable("item.soberania.grimorio_do_destino.recusada", Fate.name(drawn), outcome.reason()).withStyle(ChatFormatting.RED), false);
            return null;
        }
        stack.consume(1, player);
        reveal(player, drawn);
        return drawn;
    }

    private static void reveal(ServerPlayer player, String id) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 70, 25));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("item.soberania.grimorio_do_destino.despertou").withStyle(ChatFormatting.LIGHT_PURPLE)));
        player.connection.send(new ClientboundSetTitleTextPacket(Fate.name(id).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        player.displayClientMessage(Component.empty(), true);
        Level level = player.level();
        level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 80, 0.6, 0.9, 0.6, 0.35);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.8, 0.4, 0.12);
        Component news = Component.translatable("item.soberania.grimorio_do_destino.anuncio", player.getDisplayName(), Fate.name(id).withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.LIGHT_PURPLE);
        if (BridgeConfig.FATE_NEWS.get()) player.server.getPlayerList().broadcastSystemMessage(news, false);
        else player.sendSystemMessage(news);
    }

    private static List<String> turnedDown(ItemStack stack) {
        List<String> ids = new ArrayList<>();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null) data.copyTag().getList(TURNED_DOWN, Tag.TAG_STRING).forEach(id -> ids.add(id.getAsString()));
        return ids;
    }

    private static void write(CompoundTag tag, List<String> ids) {
        ListTag list = new ListTag();
        ids.forEach(id -> list.add(StringTag.valueOf(id)));
        tag.put(TURNED_DOWN, list);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.soberania.grimorio_do_destino.dica").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.soberania.grimorio_do_destino.dica2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
