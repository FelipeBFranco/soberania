package io.github.felipebfranco.soberania.bridge.tiers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** What the powers of a player remember through a death and a restart. */
final class PowerState {
    static final Codec<PowerState> CODEC = RecordCodecBuilder.create(all -> all.group(
        Codec.FLOAT.optionalFieldOf("carga", 0F).forGetter(state -> state.meter.charge()),
        Codec.INT.optionalFieldOf("estado", 0).forGetter(state -> state.meter.surge()),
        Codec.LONG.optionalFieldOf("escudo", 0L).forGetter(state -> state.shieldReady),
        Codec.LONG.optionalFieldOf("decreto", 0L).forGetter(state -> state.decreeReady)
    ).apply(all, PowerState::new));

    final SurgeMeter meter;
    /** When the shield is back, by the clock of the main world, or 0 if it is there. */
    long shieldReady;
    /** The same for the decree. */
    long decreeReady;

    PowerState() {
        this(0, 0, 0, 0);
    }

    private PowerState(float charge, int surge, long shieldReady, long decreeReady) {
        meter = new SurgeMeter(charge, surge);
        this.shieldReady = shieldReady;
        this.decreeReady = decreeReady;
    }
}
