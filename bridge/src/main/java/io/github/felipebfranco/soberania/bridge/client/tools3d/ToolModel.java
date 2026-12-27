package io.github.felipebfranco.soberania.bridge.client.tools3d;

import com.mojang.blaze3d.vertex.PoseStack;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

/** In the inventory, the flat icon the model file asks for, drawn by the game as any other. Everywhere else, the weapon of {@link ToolRenderer}. */
final class ToolModel extends BakedModelWrapper<BakedModel> {
    private final BakedModel solid;
    private final ItemOverrides holder = new ItemOverrides() {
        /** The game asks this right before it draws the item, and it is the only place that tells who holds it. */
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            ToolRenderer.heldBy(entity);
            return model;
        }
    };

    ToolModel(BakedModel icon) {
        super(icon);
        solid = new BakedModelWrapper<>(icon) {
            @Override
            public boolean isCustomRenderer() {
                return true;
            }
        };
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
        super.applyTransform(context, pose, leftHand);
        return context == ItemDisplayContext.GUI ? originalModel : solid;
    }

    @Override
    public ItemOverrides getOverrides() {
        return holder;
    }
}
