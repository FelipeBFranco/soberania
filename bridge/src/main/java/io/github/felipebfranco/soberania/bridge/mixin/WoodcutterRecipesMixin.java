package io.github.felipebfranco.soberania.bridge.mixin;

import java.util.Collection;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hexerei fills its woodcutter when a world opens, reading all 33 thousand recipes again for every kind of plank: 45 seconds
 * on the server. Only the recipes that make something wooden matter to it, so they are picked once.
 */
@Mixin(targets = "net.joefoxe.hexerei.data.recipes.WoodcutterRecipes", remap = false)
public abstract class WoodcutterRecipesMixin {
    /** The results Hexerei looks for. */
    @Unique
    private static final List<TagKey<Item>> soberania$WOODEN = List.of(ItemTags.BOATS, ItemTags.SIGNS, ItemTags.WOODEN_SLABS, ItemTags.WOODEN_STAIRS,
        ItemTags.WOODEN_DOORS, ItemTags.WOODEN_TRAPDOORS, ItemTags.WOODEN_BUTTONS, ItemTags.WOODEN_FENCES, ItemTags.FENCE_GATES, ItemTags.WOODEN_PRESSURE_PLATES);

    @Unique
    private static List<RecipeHolder<?>> soberania$wooden = List.of();

    @Inject(method = "createRecipes", at = @At("HEAD"))
    private static void soberania$pick(MinecraftServer server, CallbackInfo info) {
        soberania$wooden = server.getRecipeManager().getRecipes().stream().filter(recipe -> {
            if (recipe.value().getType() != RecipeType.CRAFTING) return false;
            ItemStack result = recipe.value().getResultItem(server.registryAccess());
            return result != null && soberania$WOODEN.stream().anyMatch(result::is);
        }).toList();
    }

    @Redirect(method = "createRecipes", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipes()Ljava/util/Collection;"))
    private static Collection<RecipeHolder<?>> soberania$onlyWooden(RecipeManager recipes) {
        return soberania$wooden;
    }

    @Inject(method = "createRecipes", at = @At("RETURN"))
    private static void soberania$forget(MinecraftServer server, CallbackInfo info) {
        soberania$wooden = List.of();
    }
}
