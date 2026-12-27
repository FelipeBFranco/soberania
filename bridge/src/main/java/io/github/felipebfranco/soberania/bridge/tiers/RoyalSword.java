package io.github.felipebfranco.soberania.bridge.tiers;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/** A sword that may answer to a swing at nothing: see {@link SwordPowers#swung}. */
final class RoyalSword extends SwordItem {
    RoyalSword(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        SwordPowers.swung(stack, entity, hand);
        return false;
    }
}
