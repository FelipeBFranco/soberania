package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.tiers.AreaEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only while a tool of ours breaks an area, and only for that tool. */
@Mixin(value = EventHooks.class, remap = false)
public abstract class AreaEnchantmentsMixin {
    @Inject(method = "getAllEnchantmentLevels", at = @At("HEAD"), cancellable = true)
    private static void soberania$knownAll(ItemEnchantments own, ItemStack stack, HolderLookup.RegistryLookup<Enchantment> lookup, CallbackInfoReturnable<ItemEnchantments> info) {
        ItemEnchantments known = AreaEnchantments.all(own, stack);
        if (known != null) info.setReturnValue(known);
    }

    @Inject(method = "getAllEnchantmentLevels", at = @At("RETURN"))
    private static void soberania$keepAll(ItemEnchantments own, ItemStack stack, HolderLookup.RegistryLookup<Enchantment> lookup, CallbackInfoReturnable<ItemEnchantments> info) {
        AreaEnchantments.keep(own, stack, info.getReturnValue());
    }

    @Inject(method = "getEnchantmentLevelSpecific", at = @At("HEAD"), cancellable = true)
    private static void soberania$knownLevel(int own, ItemStack stack, Holder<Enchantment> enchantment, CallbackInfoReturnable<Integer> info) {
        Integer known = AreaEnchantments.level(own, stack, enchantment);
        if (known != null) info.setReturnValue(known);
    }

    @Inject(method = "getEnchantmentLevelSpecific", at = @At("RETURN"))
    private static void soberania$keepLevel(int own, ItemStack stack, Holder<Enchantment> enchantment, CallbackInfoReturnable<Integer> info) {
        AreaEnchantments.keep(own, stack, enchantment, info.getReturnValue());
    }
}
