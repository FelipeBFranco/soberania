package io.github.felipebfranco.soberania.bridge.mixin;

import java.util.Collection;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * For its creative tab, Theurgy asks every recipe of the game for its result, once per divination rod. With 33 thousand
 * recipes that held a dedicated server for over a minute when it started, long enough for the watchdog to kill it.
 * Rods only come from Theurgy's own recipes, so only those are asked.
 */
@Mixin(targets = "com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem", remap = false)
public abstract class DivinationRodItemMixin {
    @Redirect(method = "registerCreativeModeTabs", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipes()Ljava/util/Collection;"))
    private static Collection<RecipeHolder<?>> soberania$ownRecipes(RecipeManager recipes) {
        return recipes.getRecipes().stream().filter(recipe -> recipe.id().getNamespace().equals("theurgy")).toList();
    }
}
