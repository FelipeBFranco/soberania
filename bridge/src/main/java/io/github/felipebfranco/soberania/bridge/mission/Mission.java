package io.github.felipebfranco.soberania.bridge.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;

import java.util.List;
import java.util.Optional;

/** One mission of a chain. The reward's advancement is what the quest book watches. */
public record Mission(String title, String offer, String waiting, String done, List<Objective> objectives,
                      List<ItemStack> rewards, Optional<ResourceLocation> advancement) {
    public static final Codec<Mission> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("title").forGetter(Mission::title),
        Codec.STRING.fieldOf("offer").forGetter(Mission::offer),
        Codec.STRING.fieldOf("waiting").forGetter(Mission::waiting),
        Codec.STRING.fieldOf("done").forGetter(Mission::done),
        Objective.CODEC.listOf().fieldOf("objectives").forGetter(Mission::objectives),
        ItemStack.CODEC.listOf().optionalFieldOf("rewards", List.of()).forGetter(Mission::rewards),
        ResourceLocation.CODEC.optionalFieldOf("advancement").forGetter(Mission::advancement)
    ).apply(i, Mission::new));

    /** Missions given in order by one NPC: {@code data/<ns>/missions/<id>.json}. */
    public record Chain(List<Mission> missions, String finished) {
        public static final Codec<Chain> CODEC = RecordCodecBuilder.create(i -> i.group(
            Mission.CODEC.listOf().fieldOf("missions").forGetter(Chain::missions),
            Codec.STRING.fieldOf("finished").forGetter(Chain::finished)
        ).apply(i, Chain::new));
    }

    /** Exactly one of the optional fields says what has to be done; {@code text} is what the player reads. */
    public record Objective(String text, int amount, Optional<String> kill, Optional<ItemCost> deliver,
                            Optional<ResourceLocation> advancement, Optional<String> visit) {
        static final Codec<Objective> CODEC = RecordCodecBuilder.<Objective>create(i -> i.group(
            Codec.STRING.fieldOf("text").forGetter(Objective::text),
            Codec.intRange(1, 10000).optionalFieldOf("amount", 1).forGetter(Objective::amount),
            Codec.STRING.optionalFieldOf("kill").forGetter(Objective::kill),
            ItemCost.CODEC.optionalFieldOf("deliver").forGetter(Objective::deliver),
            ResourceLocation.CODEC.optionalFieldOf("advancement").forGetter(Objective::advancement),
            Codec.STRING.optionalFieldOf("visit").forGetter(Objective::visit)
        ).apply(i, Objective::new)).validate(o -> {
            long kinds = java.util.stream.Stream.of(o.kill, o.deliver, o.advancement, o.visit).filter(Optional::isPresent).count();
            return kinds == 1 ? com.mojang.serialization.DataResult.success(o)
                : com.mojang.serialization.DataResult.error(() -> "objective \"" + o.text + "\" needs exactly one of kill, deliver, advancement, visit");
        });
    }
}
