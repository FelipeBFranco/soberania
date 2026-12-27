package io.github.felipebfranco.soberania.bridge.tiers;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/** What a whole set of the kingdom's armor gives. Each metal also has the powers of the ones below it, and each power has its own switch. */
public enum ArmorPower {
    FIRE(RoyalMetal.STIFLERITA, "fogo", "Imune a fogo e lava."),
    STEADY(RoyalMetal.STIFLERITA, "firmeza", "Não é empurrado por golpe nem explosão."),
    EMBER(RoyalMetal.STIFLERITA, "brasa", "Quem bate de perto pega fogo."),
    BOILER(RoyalMetal.STIFLERITA, "caldeira", "Bater e apanhar enche a pressão; cheia, sobrecarga de força e velocidade."),
    PISTONS(RoyalMetal.STIFLERITA, "pistoes", "Correndo, atropela os inimigos; a queda não machuca e solta uma onda de choque.");

    public final RoyalMetal metal;
    public final String id;
    private final String about;
    private ModConfigSpec.BooleanValue on;

    ArmorPower(RoyalMetal metal, String id, String about) {
        this.metal = metal;
        this.id = id;
        this.about = about;
    }

    static void define(ModConfigSpec.Builder builder) {
        for (ArmorPower power : values()) power.on = builder.comment(power.about).define("metais.armadura.poderes." + power.id, true);
    }

    public boolean isOn() {
        return on.get();
    }

    /** Whether somebody with this whole set on has it. */
    public boolean in(@Nullable RoyalMetal worn) {
        return worn != null && worn.compareTo(metal) >= 0 && isOn();
    }

    /** Whether it is the kind that fills the gauge. */
    public boolean isSurge() {
        return this == BOILER;
    }

    /** The one special state of a set: that of its own metal, or the best one below that is on. */
    @Nullable
    public static ArmorPower surgeOf(@Nullable RoyalMetal worn) {
        return BOILER.in(worn) ? BOILER : null;
    }
}
