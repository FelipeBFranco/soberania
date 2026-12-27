package io.github.felipebfranco.soberania.bridge.tiers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** What the powers of a player remember through a death and a restart. */
final class PowerState {
    static final Codec<PowerState> CODEC = RecordCodecBuilder.create(all -> all.group(
        Codec.FLOAT.optionalFieldOf("carga", 0F).forGetter(state -> state.meter.charge()),
        Codec.INT.optionalFieldOf("estado", 0).forGetter(state -> state.meter.surge())
    ).apply(all, PowerState::new));

    final SurgeMeter meter;

    PowerState() {
        this(0, 0);
    }

    private PowerState(float charge, int surge) {
        meter = new SurgeMeter(charge, surge);
    }
}
