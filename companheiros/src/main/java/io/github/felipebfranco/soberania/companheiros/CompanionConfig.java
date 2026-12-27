package io.github.felipebfranco.soberania.companheiros;

import io.github.felipebfranco.soberania.companheiros.entity.Species;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.Map;

/** {@code config/soberania_companheiros-common.toml}. */
public final class CompanionConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SPAWN = BUILDER
        .comment("Os companheiros nascem sozinhos no mundo. Desligado, só por ovo ou comando.")
        .define("nascimento.ligado", true);

    private static final Map<Species, ModConfigSpec.IntValue> ONE_IN = new EnumMap<>(Species.class);

    static {
        for (Species species : Species.values()) {
            ONE_IN.put(species, BUILDER
                .comment("Só um em cada tantos chunks dos biomas dele aceita " + species.id() + ". Maior é mais raro; 0 nunca nasce.")
                .defineInRange("nascimento.um_em_cada." + species.id(), species.oneIn(), 0, 100000));
        }
    }

    public static final ModConfigSpec.DoubleValue RIDDEN_SPEED = BUILDER
        .comment("Multiplica a velocidade das montarias.")
        .defineInRange("montaria.velocidade", 1.0, 0.1, 3.0);

    public static final ModConfigSpec.IntValue BLADES = BUILDER
        .comment("Quantas espadas o guardião solta por ataque.")
        .defineInRange("guardiao.espadas", 4, 0, 8);

    public static final ModConfigSpec.DoubleValue BLADE_DAMAGE = BUILDER
        .comment("Dano de cada espada, em meios corações.")
        .defineInRange("guardiao.dano_da_espada", 5.0, 0.0, 1000.0);

    public static final ModConfigSpec.IntValue BLADE_COOLDOWN = BUILDER
        .comment("Recarga das espadas, em segundos.")
        .defineInRange("guardiao.recarga_das_espadas", 4, 1, 600);

    public static final ModConfigSpec.DoubleValue SHIELD_POOL = BUILDER
        .comment("Quanto dano o escudo segura antes de quebrar, em meios corações. 0 desliga o escudo.")
        .defineInRange("guardiao.forca_do_escudo", 20.0, 0.0, 10000.0);

    public static final ModConfigSpec.IntValue SHIELD_SECONDS = BUILDER
        .comment("Quanto tempo o escudo dura, em segundos.")
        .defineInRange("guardiao.duracao_do_escudo", 6, 1, 120);

    public static final ModConfigSpec.IntValue SHIELD_COOLDOWN = BUILDER
        .comment("Recarga do escudo, em segundos, contada a partir de quando ele abre.")
        .defineInRange("guardiao.recarga_do_escudo", 30, 1, 3600);

    static final ModConfigSpec SPEC = BUILDER.build();

    private CompanionConfig() {}

    public static int oneIn(Species species) {
        return ONE_IN.get(species).get();
    }
}
