package io.github.felipebfranco.soberania.bridge.client.armor3d;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.armor3d.ArmorMotion.Moment;
import io.github.felipebfranco.soberania.bridge.tiers.RoyalArmor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.resources.ResourceLocation;

/** Gives each piece of the kingdom's armor its own model. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ArmorSetup {
    private ArmorSetup() {}

    @SubscribeEvent
    public static void onRegisterExtensions(RegisterClientExtensionsEvent event) {
        BuiltInRegistries.ITEM.stream().filter(RoyalArmor.class::isInstance).map(RoyalArmor.class::cast).forEach(piece -> event.registerItem(new Worn(piece), piece));
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_gauge"), PowerGauge::draw);
    }

    private static final class Worn implements IClientItemExtensions {
        private final RoyalArmor piece;
        private RoyalArmorModel model;

        Worn(RoyalArmor piece) {
            this.piece = piece;
        }

        private RoyalArmorModel model() {
            if (model == null) model = new RoyalArmorModel(piece.metal, switch (piece.getType()) {
                case HELMET -> "elmo";
                case LEGGINGS -> "calca";
                case BOOTS -> "botas";
                default -> "peitoral";
            });
            return model;
        }

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity body, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            return model();
        }

        @Override
        public Model getGenericArmorModel(LivingEntity body, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            Model dressed = IClientItemExtensions.super.getGenericArmorModel(body, stack, slot, original);
            model().rest();
            return dressed;
        }

        @Override
        public void setupModelAnimations(LivingEntity body, ItemStack stack, EquipmentSlot slot, Model given, float swing, float swingAmount, float partial, float age, float yaw, float pitch) {
            if (given != model) return;
            boolean moves = BridgeConfig.METAL_MOTION.get();
            Pose pose = body.getPose();
            model.move(new Moment(moves ? age : 0, Math.min(1, swingAmount), moves ? Mth.sin(body.getAttackAnim(partial) * Mth.PI) : 0,
                ClientMetalPowers.air(body, partial), pose == Pose.FALL_FLYING || pose == Pose.SWIMMING ? 1 : 0, ClientMetalPowers.surge(body, partial), BackRoom.isFree(body)));
        }

        /** Asked right before each layer is drawn. */
        @Override
        public int getArmorLayerTintColor(ItemStack stack, LivingEntity body, ArmorMaterial.Layer layer, int index, int fallback) {
            model().shine(index == 1);
            return 0xFFFFFFFF;
        }
    }
}
