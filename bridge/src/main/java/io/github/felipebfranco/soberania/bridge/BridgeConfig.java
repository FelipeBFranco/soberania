package io.github.felipebfranco.soberania.bridge;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/soberania_bridge-common.toml}. */
public final class BridgeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CAPITAL = BUILDER
        .comment("Ergue a capital no ponto de nascimento dos mundos novos. Mundos planos nunca a recebem.")
        .define("capital.erguer_em_mundos_novos", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    private BridgeConfig() {}
}
