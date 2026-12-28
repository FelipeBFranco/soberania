package io.github.felipebfranco.soberania.bridge.tiers;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Three tools and an ingot become one, and what was enchanted on them goes along. */
public final class PaxelRecipe extends ShapelessRecipe {
    private PaxelRecipe(ShapelessRecipe plain) {
        super(plain.getGroup(), plain.category(), plain.getResultItem(null), plain.getIngredients());
    }

    /** The best level of each enchantment. When two of them cannot live together, the one on the tool that comes first on the table stays. */
    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack paxel = super.assemble(input, registries);
        ItemEnchantments.Mutable all = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(paxel));
        for (ItemStack tool : input.items()) {
            for (Object2IntMap.Entry<Holder<Enchantment>> one : EnchantmentHelper.getEnchantmentsForCrafting(tool).entrySet()) {
                Holder<Enchantment> enchantment = one.getKey();
                if (all.getLevel(enchantment) == 0 && !EnchantmentHelper.isEnchantmentCompatible(all.keySet(), enchantment)) continue;
                all.upgrade(enchantment, one.getIntValue());
            }
        }
        EnchantmentHelper.setEnchantments(paxel, all.toImmutable());
        return paxel;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return TierContent.PAXEL_RECIPE.get();
    }

    static final class Serializer implements RecipeSerializer<PaxelRecipe> {
        private static final MapCodec<PaxelRecipe> CODEC = RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(PaxelRecipe::new, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, PaxelRecipe> STREAM_CODEC = RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(PaxelRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<PaxelRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PaxelRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
