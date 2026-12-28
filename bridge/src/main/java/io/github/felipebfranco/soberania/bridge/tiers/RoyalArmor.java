package io.github.felipebfranco.soberania.bridge.tiers;

import com.google.common.base.Suppliers;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.jetbrains.annotations.Nullable;

/** One piece. Its own gifts are attributes, so that wearing it costs nothing per tick; the powers come with the whole set: see {@link ArmorPowers}. */
public final class RoyalArmor extends ArmorItem {
    public final RoyalMetal metal;
    private final Supplier<ItemAttributeModifiers> modifiers;
    private final ResourceLocation texture;

    RoyalArmor(RoyalMetal metal, Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
        this.metal = metal;
        texture = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/models/armor/" + metal.id + ".png");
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
            case BOOTS -> perks.elements() ? with(armor, Attributes.STEP_HEIGHT, 0.5, Operation.ADD_VALUE) : armor;
            case LEGGINGS -> {
                ItemAttributeModifiers given = with(armor, Attributes.MOVEMENT_SPEED, perks.speed(), Operation.ADD_MULTIPLIED_BASE);
                yield perks.elements() ? with(given, NeoForgeMod.SWIM_SPEED, 0.5, Operation.ADD_MULTIPLIED_BASE) : given;
            }
            case CHESTPLATE -> with(armor, Attributes.MAX_HEALTH, perks.life(), Operation.ADD_VALUE);
            default -> armor;
        };
    }

    // Nothing wears it out, not even what goes around the game's own mark of the unbreakable.

    @Override
    public void setDamage(ItemStack stack, int damage) {}

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return 0;
    }

    /** On the ground: fire and lava are the game's own mark. */
    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return texture;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("soberania.armadura.conjunto").withStyle(ChatFormatting.GOLD));
        ArmorPower surge = ArmorPower.surgeOf(metal);
        boolean all = flag.hasShiftDown() || metal == RoyalMetal.STIFLERITA;
        if (!all) {
            Component below = Component.translatable("soberania.armadura.metal." + RoyalMetal.values()[metal.ordinal() - 1].id);
            lines.add(Component.literal(" ").append(Component.translatable("soberania.armadura.debaixo", below)).withStyle(ChatFormatting.DARK_GRAY));
        }
        for (ArmorPower power : ArmorPower.values()) {
            // The rest is a list too long for the screen: it opens with Shift.
            if (!power.in(metal) || power.isSurge() && power != surge || !all && power.metal != metal && power != surge) continue;
            lines.add(Component.literal(" ").append(power.tip().withStyle(power.isSurge() ? ChatFormatting.YELLOW : ChatFormatting.GRAY)));
        }
    }

    private ItemAttributeModifiers with(ItemAttributeModifiers base, Holder<Attribute> attribute, double amount, Operation operation) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_real." + type.getName());
        return base.withModifierAdded(attribute, new AttributeModifier(id, amount, operation), EquipmentSlotGroup.bySlot(type.getSlot()));
    }
}
