package io.github.felipebfranco.soberania.bridge.adaptability;

import org.jetbrains.annotations.Nullable;

/**
 * What surrounds the bearer and can be learned like an attack. Some of them also hurt: those share their lesson with the damage, so that
 * burning teaches to walk in lava, and lava teaches not to burn. The keys are saved with the player.
 */
public enum Place {
    WATER("agua", false, "água", "Você se adaptou à água: agora nada como quem usa pés de pato."),
    LAVA("fogo", true, "fogo e lava", "Você se adaptou ao fogo: ele não queima mais, e dentro da lava você anda como em terra firme. Segure o pulo para subir."),
    COLD("minecraft:freeze", true, "frio", "Você se adaptou ao frio: não congela mais, e a neve fofa aguenta o seu peso."),
    NO_AIR("minecraft:drown", true, "falta de ar", "Você se adaptou ao afogamento: agora respira debaixo d'água."),
    STUCK("preso", false, "o que prende", "Você se adaptou ao que prende: teias, espinhos e parecidos não seguram mais você."),
    DARK("escuro", false, "escuridão", "Você se adaptou à escuridão: agora enxerga no escuro."),
    FALL("minecraft:fall", true, "queda", "Você se adaptou à queda: cair não machuca mais."),
    VOID("vazio", false, "vazio", "Você se adaptou ao vazio: em vez de morrer, voa por um tempo, até sair dele.");

    private final String key;
    private final boolean alsoDamage;
    private final String title;
    private final String gift;

    Place(String key, boolean alsoDamage, String title, String gift) {
        this.key = key;
        this.alsoDamage = alsoDamage;
        this.title = title;
        this.gift = gift;
    }

    public String key() {
        return key;
    }

    /** The lesson is the same one the damage teaches. */
    public boolean isAlsoDamage() {
        return alsoDamage;
    }

    public String title() {
        return title;
    }

    public String gift() {
        return gift;
    }

    int bit() {
        return 1 << ordinal();
    }

    @Nullable
    public static Place of(String key) {
        for (Place place : values()) if (place.key.equals(key)) return place;
        return null;
    }
}
