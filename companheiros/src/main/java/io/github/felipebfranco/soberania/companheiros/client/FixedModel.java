package io.github.felipebfranco.soberania.companheiros.client;

import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

/** Model, texture and animations under one name. The files come from {@code arte/gerar.py}. */
class FixedModel<T extends GeoAnimatable> extends GeoModel<T> {
    private final ResourceLocation model, texture, animations;

    FixedModel(String name) {
        this(name, name);
    }

    /** The same drawing with another paint. */
    FixedModel(String name, String paint) {
        model = SoberaniaCompanheiros.id("geo/entity/" + name + ".geo.json");
        texture = SoberaniaCompanheiros.id("textures/entity/" + paint + ".png");
        animations = SoberaniaCompanheiros.id("animations/entity/" + name + ".animation.json");
    }

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return model;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return animations;
    }
}
