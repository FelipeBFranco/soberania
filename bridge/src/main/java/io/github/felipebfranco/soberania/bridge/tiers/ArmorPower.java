package io.github.felipebfranco.soberania.bridge.tiers;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/** What a whole set of the kingdom's armor gives. Each metal also has the powers of the ones below it, and each power has its own switch. */
public enum ArmorPower {
    FIRE(RoyalMetal.STIFLERITA, "fogo", "Imune a fogo e lava."),
    STEADY(RoyalMetal.STIFLERITA, "firmeza", "Não é empurrado por golpe nem explosão."),
    EMBER(RoyalMetal.STIFLERITA, "brasa", "Quem bate de perto pega fogo."),
    BOILER(RoyalMetal.STIFLERITA, "caldeira", "Bater e apanhar enche a pressão; cheia, sobrecarga de força e velocidade."),
    PISTONS(RoyalMetal.STIFLERITA, "pistoes", "Correndo, atropela os inimigos; a queda não machuca e solta uma onda de choque."),
    WATER(RoyalMetal.VELARITA, "respirar", "Respira debaixo da água."),
    NIGHT(RoyalMetal.VELARITA, "visao", "Enxerga no escuro."),
    RESONANCE(RoyalMetal.VELARITA, "ressonancia", "No lugar da caldeira: magia mais forte pela metade do custo, e os cristais atiram sozinhos. Usar magia também enche o medidor."),
    SHIELD(RoyalMetal.VELARITA, "escudo", "De tempos em tempos um cristal segura um golpe e devolve estilhaços."),
    STEP(RoyalMetal.VELARITA, "passo", "Teleporte curto para onde se olha; o cristal que fica explode sem quebrar bloco."),
    FLIGHT(RoyalMetal.SOBERANIO, "voo", "Voa."),
    AURA(RoyalMetal.SOBERANIO, "aura", "Amigos, companheiros, sombras e súditos por perto ficam mais fortes."),
    CORONATION(RoyalMetal.SOBERANIO, "coroacao", "No lugar da ressonância, e com tudo o que ela faz: mais dano e resistência, e os inimigos comuns por perto se ajoelham sem conseguir atacar."),
    DECREE(RoyalMetal.SOBERANIO, "decreto", "De tempos em tempos, o golpe que mataria deixa o jogador com parte da vida e solta uma explosão de luz.");

    public static final String STEP_KEY = "key.soberania_bridge.passo_de_cristal";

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
        return this == BOILER || this == RESONANCE || this == CORONATION;
    }

    /** The line of the item's tooltip. */
    MutableComponent tip() {
        String key = "soberania.armadura.poder." + id;
        return switch (this) {
            case SHIELD -> Component.translatable(key, ArmorConfig.SHIELD_REST.get());
            case DECREE -> Component.translatable(key, ArmorConfig.DECREE_REST.get());
            case STEP -> Component.translatable(key, Component.keybind(STEP_KEY));
            default -> Component.translatable(key);
        };
    }

    /** The one special state of a set: that of its own metal, or the best one below that is on. */
    @Nullable
    public static ArmorPower surgeOf(@Nullable RoyalMetal worn) {
        return CORONATION.in(worn) ? CORONATION : RESONANCE.in(worn) ? RESONANCE : BOILER.in(worn) ? BOILER : null;
    }
}
