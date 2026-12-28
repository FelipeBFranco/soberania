package io.github.felipebfranco.soberania.bridge.mixin;

import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.reward.ItemReward;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import io.github.felipebfranco.soberania.bridge.fate.FateTome;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With a full inventory FTB Quests throws the reward on the ground and counts it as claimed. The tome of fate comes once per quest, so it waits for a free slot instead. */
@Mixin(value = TeamData.class, remap = false)
public abstract class TeamDataMixin {
    @Inject(method = "claimReward(Lnet/minecraft/server/level/ServerPlayer;Ldev/ftb/mods/ftbquests/quest/reward/Reward;ZJ)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void soberania$keepTheTome(ServerPlayer player, Reward reward, boolean notify, long when, CallbackInfo info) {
        if (reward instanceof ItemReward item && FateTome.hasNoRoom(player, item.getItem())) info.cancel();
    }
}
