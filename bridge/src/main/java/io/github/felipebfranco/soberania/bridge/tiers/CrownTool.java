package io.github.felipebfranco.soberania.bridge.tiers;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** The Crown Scepter: pickaxe, axe, shovel, hoe and sword in one. */
public final class CrownTool extends DiggerItem {
    private record Use(ItemAbility ability, SoundEvent sound) {}

    private static final List<Use> USES = List.of(new Use(ItemAbilities.AXE_STRIP, SoundEvents.AXE_STRIP), new Use(ItemAbilities.AXE_SCRAPE, SoundEvents.AXE_SCRAPE),
        new Use(ItemAbilities.AXE_WAX_OFF, SoundEvents.AXE_WAX_OFF), new Use(ItemAbilities.SHOVEL_FLATTEN, SoundEvents.SHOVEL_FLATTEN), new Use(ItemAbilities.HOE_TILL, SoundEvents.HOE_TILL));

    CrownTool(Tier tier, TagKey<Block> blocks, Properties properties) {
        super(tier, blocks, properties);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(ability) || ItemAbilities.DEFAULT_AXE_ACTIONS.contains(ability) || ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(ability)
            || ItemAbilities.DEFAULT_HOE_ACTIONS.contains(ability) || ItemAbilities.DEFAULT_SWORD_ACTIONS.contains(ability);
    }

    /** A shovel's path comes before a hoe's field, as each would do alone; sneaking asks for the field. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        for (Use use : USES) {
            if (use.ability == ItemAbilities.SHOVEL_FLATTEN && context.isSecondaryUseActive()) continue;
            BlockState changed = state.getToolModifiedState(context, use.ability, false);
            if (changed == null) continue;
            Player player = context.getPlayer();
            level.playSound(player, pos, use.sound, SoundSource.BLOCKS, 1, 1);
            if (use.ability == ItemAbilities.AXE_SCRAPE) level.levelEvent(player, LevelEvent.PARTICLES_SCRAPE, pos, 0);
            if (use.ability == ItemAbilities.AXE_WAX_OFF) level.levelEvent(player, LevelEvent.PARTICLES_WAX_OFF, pos, 0);
            if (!level.isClientSide) level.setBlock(pos, changed, Block.UPDATE_ALL_IMMEDIATE);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }
}
