package io.github.felipebfranco.soberania.bridge.client.armor3d;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.Map;
import java.util.WeakHashMap;

/** Whether the back is free: with an elytra or a backpack on, what the armor has there steps aside. */
final class BackRoom {
    /** Everything worn in the slots of Curios, in a row. The game hands back the same one Curios made, and nothing when it is not there. */
    private static final EntityCapability<IItemHandler, Void> CURIOS = EntityCapability.createVoid(ResourceLocation.fromNamespaceAndPath("curios", "item_handler"), IItemHandler.class);
    private static final int LOOK_AGAIN = 20;

    private record Seen(int at, boolean free) {}

    private static final Map<LivingEntity, Seen> SEEN = new WeakHashMap<>();

    private BackRoom() {}

    static boolean isFree(LivingEntity body) {
        Seen seen = SEEN.get(body);
        if (seen == null || body.tickCount < seen.at || body.tickCount - seen.at > LOOK_AGAIN) SEEN.put(body, seen = new Seen(body.tickCount, look(body)));
        return seen.free;
    }

    private static boolean look(LivingEntity body) {
        IItemHandler worn = body.getCapability(CURIOS);
        if (worn == null) return true;
        for (int i = 0; i < worn.getSlots(); i++) if (isBulky(worn.getStackInSlot(i))) return false;
        return true;
    }

    private static boolean isBulky(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return stack.getItem() instanceof ElytraItem || id.contains("backpack") || id.contains("elytra") || id.contains("jetpack");
    }
}
