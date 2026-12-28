package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.felipebfranco.soberania.bridge.loot.ChestCleaner;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A global loot modifier would not do: they run in no fixed order (HashMap), and this has to see what all of them added. */
@Mixin(LootTable.class)
public abstract class LootTableMixin {
    @ModifyExpressionValue(method = "fill", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> soberania$cleanChest(ObjectArrayList<ItemStack> loot, @Local(argsOnly = true) Container container, @Local LootContext context) {
        ChestCleaner.clean((LootTable) (Object) this, container, context, loot);
        return loot;
    }
}
