package io.github.felipebfranco.soberania.companheiros.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** While the Okami fights, its arena stays as it is: no walls to hide behind, no box around it, no hole to stand in. */
public final class ArenaEvents {
    private ArenaEvents() {}

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!SunAltarEntity.sealed(event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        tell(event.getEntity());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!SunAltarEntity.sealed(event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        tell(event.getPlayer());
    }

    @SubscribeEvent
    public static void onBucket(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getItemStack().getItem() instanceof BucketItem) || !sealed(event.getLevel(), event.getEntity())) return;
        event.setCanceled(true);
        tell(event.getEntity());
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> SunAltarEntity.sealed(event.getLevel(), pos));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SunAltarEntity.forgetFights();
    }

    private static boolean sealed(LevelAccessor level, Entity who) {
        return SunAltarEntity.sealed(level, BlockPos.containing(who.position()));
    }

    private static void tell(Entity who) {
        if (who instanceof Player player && !player.level().isClientSide) player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.arena_intocavel"), true);
    }
}
