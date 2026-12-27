package io.github.felipebfranco.soberania.bridge.tiers;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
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

/** Many tools in one: the paxels are pickaxe, axe and shovel, and the Crown Scepter is also hoe and sword. */
public final class ManyTool extends DiggerItem {
    private static final List<Set<ItemAbility>> PAXEL = List.of(ItemAbilities.DEFAULT_PICKAXE_ACTIONS, ItemAbilities.DEFAULT_AXE_ACTIONS, ItemAbilities.DEFAULT_SHOVEL_ACTIONS),
        SCEPTER = List.of(ItemAbilities.DEFAULT_PICKAXE_ACTIONS, ItemAbilities.DEFAULT_AXE_ACTIONS, ItemAbilities.DEFAULT_SHOVEL_ACTIONS, ItemAbilities.DEFAULT_HOE_ACTIONS, ItemAbilities.DEFAULT_SWORD_ACTIONS);
    /** What a click on a block does, in order. A shovel's path comes before a hoe's field, as each would do alone; sneaking asks for the field. */
    private static final List<ItemAbility> USES = List.of(ItemAbilities.AXE_STRIP, ItemAbilities.AXE_SCRAPE, ItemAbilities.AXE_WAX_OFF, ItemAbilities.SHOVEL_FLATTEN, ItemAbilities.SHOVEL_DOUSE, ItemAbilities.HOE_TILL);

    final boolean isSword;
    private final List<Set<ItemAbility>> abilities;

    ManyTool(boolean isSword, Tier tier, TagKey<Block> blocks, Properties properties) {
        super(tier, blocks, properties);
        this.isSword = isSword;
        abilities = isSword ? SCEPTER : PAXEL;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        for (Set<ItemAbility> tool : abilities) if (tool.contains(ability)) return true;
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        for (ItemAbility use : USES) {
            if (!canPerformAction(context.getItemInHand(), use) || use == ItemAbilities.SHOVEL_FLATTEN && !canFlatten(context)) continue;
            BlockState changed = state.getToolModifiedState(context, use, false);
            if (changed == null) continue;
            SoundEvent sound = use == ItemAbilities.AXE_STRIP ? SoundEvents.AXE_STRIP : use == ItemAbilities.AXE_SCRAPE ? SoundEvents.AXE_SCRAPE : use == ItemAbilities.AXE_WAX_OFF ? SoundEvents.AXE_WAX_OFF
                : use == ItemAbilities.SHOVEL_FLATTEN ? SoundEvents.SHOVEL_FLATTEN : use == ItemAbilities.HOE_TILL ? SoundEvents.HOE_TILL : null;
            if (sound != null) level.playSound(player, pos, sound, SoundSource.BLOCKS, 1, 1);
            if (use == ItemAbilities.AXE_SCRAPE) level.levelEvent(player, LevelEvent.PARTICLES_SCRAPE, pos, 0);
            if (use == ItemAbilities.AXE_WAX_OFF) level.levelEvent(player, LevelEvent.PARTICLES_WAX_OFF, pos, 0);
            if (use == ItemAbilities.SHOVEL_DOUSE && !level.isClientSide) level.levelEvent(null, LevelEvent.SOUND_EXTINGUISH_FIRE, pos, 0);
            if (!level.isClientSide) level.setBlock(pos, changed, Block.UPDATE_ALL_IMMEDIATE);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    /** As a shovel: never from below nor under another block. Sneaking leaves the ground to the hoe, when there is one. */
    private boolean canFlatten(UseOnContext context) {
        return context.getClickedFace() != Direction.DOWN && context.getLevel().getBlockState(context.getClickedPos().above()).isAir() && !(isSword && context.isSecondaryUseActive());
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        SwordPowers.swung(stack, entity, hand);
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }
}
