package io.github.felipebfranco.soberania.bridge.nations;

import io.github.felipebfranco.soberania.bridge.nations.core.Contract;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Jobs the kingdoms hand out. One at a time for each player; friends close by hunt for each other's. */
public final class Contracts {
    private static final double SHARED_RADIUS_SQR = 32 * 32;
    private static final int THANKS = 6;

    private Contracts() {}

    /** The player's running job, if its deadline has not passed. */
    static @Nullable Contract of(NationData data, ServerPlayer player) {
        Contract contract = data.contracts.get(player.getUUID());
        if (contract == null) return null;
        if (data.world.nations.containsKey(contract.nation) && (contract.isDone() || data.world.day <= contract.until)) return contract;
        data.contracts.remove(player.getUUID());
        data.setDirty();
        return null;
    }

    /** What the player's own screen shows of the job. */
    public record Running(String nation, String target, int done, int amount) {}

    public static @Nullable Running running(ServerPlayer player) {
        NationData data = NationData.of(player.server);
        Contract contract = data.contracts.isEmpty() ? null : of(data, player);
        return contract == null ? null : new Running(data.world.nations.get(contract.nation).name, contract.target(), contract.done, contract.amount());
    }

    static void accept(NationData data, ServerPlayer player, Contract contract) {
        data.contracts.put(player.getUUID(), contract);
        data.setDirty();
    }

    /** Pays the job and lets the nation remember who solved its problem. */
    static void settle(NationData data, ServerPlayer player, Nation nation, @Nullable Nation home) {
        Contract contract = data.contracts.remove(player.getUUID());
        data.setDirty();
        ItemHandlerHelper.giveItemToPlayer(player, NationCoin.of(nation, contract.coins));
        if (home != null) data.world.between(home, nation).remember("limpou as nossas estradas", THANKS, data.world.day + 20);
    }

    static String describe(Contract contract) {
        return contract.amount() + " " + contract.target();
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        LivingEntity killer = event.getSource().getEntity() instanceof OwnableEntity pet && pet.getOwner() instanceof LivingEntity owner ? owner
            : event.getSource().getEntity() instanceof LivingEntity living ? living : null;
        if (!(killer instanceof ServerPlayer hunter)) return;
        NationData data = NationData.of(hunter.server);
        if (data.contracts.isEmpty()) return;
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        for (ServerPlayer player : hunter.serverLevel().players()) {
            if (player != hunter && player.distanceToSqr(hunter) > SHARED_RADIUS_SQR) continue;
            Contract contract = of(data, player);
            if (contract == null || !contract.count(type)) continue;
            data.setDirty();
            Nation nation = data.world.nations.get(contract.nation);
            player.displayClientMessage(Component.literal(nation.name + ": " + contract.done + "/" + contract.amount() + " " + contract.target()).withStyle(ChatFormatting.GOLD), true);
            if (contract.isDone()) player.sendSystemMessage(Nations.prefix().append(Component.literal("Trabalho feito. Receba com o emissário ou no posto de " + nation.name + ".")
                .withStyle(ChatFormatting.YELLOW)));
        }
    }
}
