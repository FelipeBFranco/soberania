package io.github.felipebfranco.soberania.bridge.tiers;

import com.google.common.base.Suppliers;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Armor whose gifts are attributes, so that wearing it costs the server nothing per tick. Fire is the exception: see {@link TierEvents}. */
public final class RoyalArmor extends ArmorItem {
    public final RoyalMetal metal;
    private final Supplier<ItemAttributeModifiers> modifiers;

    RoyalArmor(RoyalMetal metal, Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
        this.metal = metal;
        modifiers = Suppliers.memoize(() -> withGifts(super.getDefaultAttributeModifiers()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
    }

    private ItemAttributeModifiers withGifts(ItemAttributeModifiers armor) {
        RoyalMetal.Perks perks = metal.perks;
        return switch (type) {
            case BOOTS -> {
                ItemAttributeModifiers given = with(armor, Attributes.FALL_DAMAGE_MULTIPLIER, -1, Operation.ADD_VALUE);
                yield perks.elements() ? with(given, Attributes.STEP_HEIGHT, 0.5, Operation.ADD_VALUE) : given;
            }
            case LEGGINGS -> {
                ItemAttributeModifiers given = with(armor, Attributes.MOVEMENT_SPEED, perks.speed(), Operation.ADD_MULTIPLIED_BASE);
                yield perks.elements() ? with(given, NeoForgeMod.SWIM_SPEED, 0.5, Operation.ADD_MULTIPLIED_BASE) : given;
            }
            case CHESTPLATE -> {
                ItemAttributeModifiers given = with(armor, Attributes.MAX_HEALTH, perks.life(), Operation.ADD_VALUE);
                yield perks.sovereign() ? with(given, NeoForgeMod.CREATIVE_FLIGHT, 1, Operation.ADD_VALUE) : given;
            }
            case HELMET -> perks.elements() ? with(armor, Attributes.OXYGEN_BONUS, 1024, Operation.ADD_VALUE) : armor;
            default -> armor;
        };
    }

    private ItemAttributeModifiers with(ItemAttributeModifiers base, Holder<Attribute> attribute, double amount, Operation operation) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_real." + type.getName());
        return base.withModifierAdded(attribute, new AttributeModifier(id, amount, operation), EquipmentSlotGroup.bySlot(type.getSlot()));
    }
}
