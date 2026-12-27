package io.github.felipebfranco.soberania.companheiros.temple;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import io.github.felipebfranco.soberania.companheiros.entity.Companion;
import io.github.felipebfranco.soberania.companheiros.entity.Species;
import io.github.felipebfranco.soberania.companheiros.entity.SunBoss;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.List;
import java.util.UUID;

/**
 * How the Okami is tamed, all in one place: each one who fought gets a sun ember of their own and offers it to the beaten Okami, which
 * always accepts it. Each fighter gets one Okami; the altar remembers who is still owed theirs.
 */
public final class SunPact {
    private static final ResourceLocation VICTORY = SoberaniaCompanheiros.id("vencer_okami");

    private SunPact() {}

    /** Whose ember it is. */
    public record Bond(UUID id, String name) {
        public static final Codec<Bond> CODEC = RecordCodecBuilder.create(it -> it.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Bond::id), Codec.STRING.fieldOf("nome").forGetter(Bond::name)).apply(it, Bond::new));
    }

    public static class Ember extends Item {
        public Ember(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            Bond bond = stack.get(CompanionContent.BOND.get());
            if (bond != null) lines.add(Component.translatable("item.soberania_companheiros.brasa_do_sol.dono", bond.name()).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("item.soberania_companheiros.brasa_do_sol.uso").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }
    }

    /** The victory of one fighter: the advancement and the ember. Returns the experience it is worth, more for the first one. */
    static int honor(ServerPlayer player) {
        AdvancementHolder advancement = player.server.getAdvancements().get(VICTORY);
        boolean first = advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone();
        if (first) {
            for (String left : player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) player.getAdvancements().award(advancement, left);
        }
        giveEmber(player);
        return first ? CompanionConfig.XP_FIRST.get() : CompanionConfig.XP_AGAIN.get();
    }

    private static void giveEmber(ServerPlayer player) {
        if (!hasEmber(player)) {
            ItemStack ember = new ItemStack(CompanionContent.EMBER.get());
            ember.set(CompanionContent.BOND.get(), new Bond(player.getUUID(), player.getGameProfile().getName()));
            if (!player.getInventory().add(ember)) player.drop(ember, false);
        }
        player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.rendeu"), false);
    }

    private static boolean hasEmber(Player player) {
        return player.getInventory().contains(stack -> isOf(stack, player));
    }

    private static boolean isOf(ItemStack stack, Player player) {
        Bond bond = stack.get(CompanionContent.BOND.get());
        return stack.is(CompanionContent.EMBER.get()) && bond != null && bond.id().equals(player.getUUID());
    }

    /** For who lost the ember. An extra one is worth nothing: the altar owes only one Okami. */
    static boolean giveAgain(ServerPlayer player, SunAltarEntity altar) {
        if (!altar.owed().contains(player.getUUID()) || hasEmber(player)) return false;
        giveEmber(player);
        return true;
    }

    /** A player used something on the Okami while it lies down. */
    public static void offer(ServerPlayer player, SunAltarEntity altar, SunBoss okami, ItemStack stack) {
        if (!stack.is(CompanionContent.EMBER.get())) {
            if (!giveAgain(player, altar)) say(player, altar.owed().contains(player.getUUID()) ? "ofereca_a_brasa" : "so_quem_venceu");
            return;
        }
        if (!isOf(stack, player)) {
            say(player, "brasa_de_outro");
            return;
        }
        if (!altar.owed().contains(player.getUUID())) {
            say(player, "so_quem_venceu");
            return;
        }
        ServerLevel level = player.serverLevel();
        Companion friend = CompanionContent.type(Species.OKAMI).get().create(level);
        if (friend == null) return;
        Vec3 way = player.position().subtract(okami.position()).multiply(1, 0, 1).normalize();
        // The last one owed takes the Okami that is there; before that, theirs comes out beside it.
        boolean last = altar.owed().size() == 1 && okami.mode() == SunBoss.Mode.SERENE;
        Vec3 spot = last ? okami.position() : okami.position().add(way.scale(okami.getBbWidth() / 2 + 1.2));
        friend.moveTo(spot.x, spot.y, spot.z, okami.getYRot(), 0);
        if (EventHooks.onAnimalTame(friend, player)) return;
        stack.shrink(1);
        altar.settle(player.getUUID());
        if (last) okami.discard();
        friend.setOrderedToSit(true);
        level.addFreshEntity(friend);
        friend.tame(player);
        level.broadcastEntityEvent(friend, (byte) 7);
        level.sendParticles(ParticleTypes.FLAME, spot.x, spot.y + 1, spot.z, 60, 0.6, 0.8, 0.6, 0.06);
        friend.playSound(SoundEvents.WOLF_HOWL, 1.5F, 0.9F);
        say(player, "aceitou");
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros." + key), true);
    }
}
