package io.github.felipebfranco.soberania.bridge.nations;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.WorldScreen;
import io.github.felipebfranco.soberania.bridge.nations.core.Culture;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.News;
import io.github.felipebfranco.soberania.bridge.nations.core.Relation;
import io.github.felipebfranco.soberania.bridge.nations.core.Words;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.minecolonies.api.colony.IColony;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The state of the world as one player sees it, ready to be drawn. The client keeps nothing. */
public record WorldView(int day, List<Entry> nations, List<String> chronicle) implements CustomPacketPayload {
    private static final int LINES = 40;
    private static final String[] STAGES = {"", "acampamento", "aldeia", "vila", "cidade", "potência"};

    /** One nation: a title for the list and finished lines for its page. */
    public record Entry(String name, int color, List<String> lines) {
        static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Entry::name,
            ByteBufCodecs.INT, Entry::color,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Entry::lines,
            Entry::new);
    }

    public static final Type<WorldView> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "world_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WorldView> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, WorldView::day,
        Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), WorldView::nations,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), WorldView::chronicle,
        WorldView::new);

    public static void show(ServerPlayer player) {
        NationData data = NationData.of(player.server);
        List<Nation> mine = data.world.nations.values().stream().filter(n -> isMember(player, n)).toList();
        List<Entry> entries = new ArrayList<>();
        data.world.nations.values().stream()
            .sorted(Comparator.comparing((Nation n) -> !mine.contains(n)).thenComparing(n -> -n.population * (n.isPlayer() ? 10 : 1)))
            .forEach(nation -> entries.add(new Entry(nation.name, nation.color, describe(player, data, nation, mine))));
        List<News> all = data.world.chronicle;
        List<String> news = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && news.size() < LINES; i--) news.add("§7Dia " + all.get(i).day() + ".§r " + all.get(i).text());
        PacketDistributor.sendToPlayer(player, new WorldView(data.world.day, entries, news));
    }

    private static boolean isMember(ServerPlayer player, Nation nation) {
        IColony colony = nation.isPlayer() ? Nations.colony(nation) : null;
        return colony != null && Nations.governs(player, colony);
    }

    private static List<String> describe(ServerPlayer player, NationData data, Nation nation, List<Nation> mine) {
        List<String> lines = new ArrayList<>();
        Culture culture = NationRules.culture(nation.culture);
        if (nation.isPlayer()) {
            IColony colony = Nations.colony(nation);
            lines.add(Government.of(nation.title).label + ", " + STAGES[nation.stage()]);
            if (colony != null) lines.add("Governo " + (nation.title.isEmpty() ? "de " + Governments.ruler(nation, colony) : Words.of(Governments.ruler(nation, colony))));
            lines.add((int) nation.population + " moradores");
        } else {
            if (culture != null && !culture.formal().isEmpty()) lines.add("§l" + culture.formal() + "§r");
            lines.add(capital(STAGES[nation.stage()]) + (culture == null ? "" : " do " + culture.people()));
            lines.add(nation.ruler + ", " + Words.of(nation.house));
            lines.add(String.format(Locale.of("pt", "BR"), "%,d almas, %d regiões", (long) nation.population * 100, nation.land));
            lines.add("Humor do povo: " + mood(nation.stability));
        }
        if (!mine.contains(nation)) {
            BlockPos post = nation.isPlayer() ? new BlockPos(nation.x, 0, nation.z) : Posts.where(data, nation);
            double dx = post.getX() - player.getX(), dz = post.getZ() - player.getZ();
            lines.add("A uns " + Math.round(Math.hypot(dx, dz) / 100) * 100 + " blocos, a " + direction(dx, dz));
            if (!nation.isPlayer()) lines.add("Posto de fronteira: x " + post.getX() + ", z " + post.getZ());
        }
        for (Nation other : data.world.nations.values()) {
            if (other == nation) continue;
            Relation relation = data.world.between(nation, other);
            if (mine.contains(other)) {
                lines.add("");
                lines.add("Com " + other.name + ": §l" + state(relation) + "§r (" + (relation.opinion() > 0 ? "+" : "") + relation.opinion() + ")");
                relation.memories.stream().sorted(Comparator.comparingInt((Relation.Memory m) -> Math.abs(m.value())).reversed()).limit(3)
                    .forEach(m -> lines.add((m.value() >= 0 ? " §2+ " : " §4– ") + m.reason()));
            } else if (relation.state == Relation.State.WAR) lines.add("§4Em guerra com " + other.name);
            else if (relation.state == Relation.State.ALLIANCE) lines.add("§2Aliança com " + other.name);
        }
        if (!nation.isPlayer()) {
            lines.add("");
            lines.add("Produz " + EnvoyTalk.name(nation.makes) + "; falta " + EnvoyTalk.name(nation.needs));
            lines.add(String.format(Locale.of("pt", "BR"), "1 %s vale %.1f bronzes", nation.coin, nation.coinValue()));
        }
        return lines;
    }

    private static String state(Relation relation) {
        return switch (relation.state) {
            case NEUTRAL -> relation.opinion() <= -30 ? "hostil" : "sem tratado";
            case TRADE -> "comércio";
            case ALLIANCE -> "aliança";
            case WAR -> "guerra";
            case TRUCE -> "trégua";
            case VASSALAGE -> "vassalagem";
        };
    }

    private static String mood(double stability) {
        return stability < 25 ? "revolta no ar" : stability < 45 ? "inquieto" : stability < 65 ? "paciente" : "satisfeito";
    }

    private static String capital(String word) {
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    private static String direction(double dx, double dz) {
        String[] names = {"leste", "sudeste", "sul", "sudoeste", "oeste", "noroeste", "norte", "nordeste"};
        return names[Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8)];
    }

    public static void handleOnClient(WorldView view, IPayloadContext context) {
        context.enqueueWork(() -> WorldScreen.show(view));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
