package io.github.felipebfranco.soberania.bridge.tiers;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** The whole set. A mixed one counts as its weakest metal, so that changing one piece at a time never takes the powers away. */
public final class RoyalSet {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD};

    private RoyalSet() {}

    @Nullable
    public static RoyalMetal worn(LivingEntity body) {
        RoyalMetal weakest = null;
        for (EquipmentSlot slot : SLOTS) {
            if (!(body.getItemBySlot(slot).getItem() instanceof RoyalArmor piece)) return null;
            if (weakest == null || piece.metal.compareTo(weakest) < 0) weakest = piece.metal;
        }
        return weakest;
    }
}
