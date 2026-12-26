package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.network.LegionPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** What goes to the disk and over the network comes back the same. No game running: only its data classes. */
public final class LegionDataTest {
    private static int checks;
    private static final ResourceLocation ZOMBIE = ResourceLocation.parse("minecraft:zombie"), SLIME = ResourceLocation.parse("minecraft:slime");

    public static void main(String[] args) throws Exception {
        strips();
        keepsTheStrongest();
        survivesTheDisk();
        timeRuns();
        travels();
        System.out.println("Legião: " + checks + " verificações, todas certas.");
    }

    private static Shadow shadow(ResourceLocation type, float life, double ep) {
        CompoundTag look = new CompoundTag();
        look.putInt("Size", 3);
        return new Shadow(type, look, new net.minecraft.nbt.ListTag(), new CompoundTag(), life, 4, ep, false, 1);
    }

    private static Legion fresh() throws Exception {
        return read(new CompoundTag());
    }

    private static Legion read(CompoundTag tag) throws Exception {
        Method load = Legion.class.getDeclaredMethod("load", CompoundTag.class, net.minecraft.core.HolderLookup.Provider.class);
        load.setAccessible(true);
        return (Legion) load.invoke(null, tag, RegistryAccess.EMPTY);
    }

    private static void strips() {
        CompoundTag look = new CompoundTag();
        for (String gone : List.of("Pos", "Health", "HomePosX", "BoundX", "AX", "hive_pos", "CustomName", "Fuse", "ManasCoreStorage", "NeoForgeData", "Brain", "HandDropChances")) look.putInt(gone, 1);
        look.putUUID("Alguem", UUID.randomUUID());
        for (String kept : List.of("Size", "Variant", "Color", "IsBaby", "ArmorItems", "Axis")) look.putInt(kept, 1);
        Shadow.strip(look);
        same(java.util.Set.of("Size", "Variant", "Color", "IsBaby", "ArmorItems", "Axis"), look.getAllKeys());
    }

    private static void keepsTheStrongest() throws Exception {
        Legion legion = fresh();
        same(true, legion.add(shadow(ZOMBIE, 20, 100), 2));
        same(true, legion.add(shadow(ZOMBIE, 60, 900), 2));
        same(true, legion.add(shadow(ZOMBIE, 5, 1), 2));
        same(60F, legion.known(ZOMBIE).life());
        same(3, legion.known(ZOMBIE).kills());
        same(true, legion.add(shadow(SLIME, 16, 1), 2));
        same(false, legion.add(shadow(ResourceLocation.parse("minecraft:cow"), 10, 1), 2));
        same(true, legion.add(shadow(SLIME, 17, 1), 2));
    }

    private static void survivesTheDisk() throws Exception {
        Legion legion = fresh();
        legion.add(shadow(ZOMBIE, 20, 123.5), 10);
        legion.slot(1).type = ZOMBIE;
        legion.slot(1).life = 0.4F;
        legion.slot(4).type = SLIME;
        legion.slot(4).wait = 72_000;
        legion.slot(4).locked = true;
        legion.lock(SLIME, 72_000);
        legion.choose(4);
        Legion back = read(legion.save(new CompoundTag(), RegistryAccess.EMPTY));
        same(legion.known(ZOMBIE), back.known(ZOMBIE));
        same(ZOMBIE, back.slot(1).type);
        same(0.4F, back.slot(1).life);
        same(72_000, back.slot(4).wait);
        same(true, back.slot(4).locked);
        same(72_000, back.lockOf(SLIME));
        same(4, back.chosen());
        same(null, back.slot(0).type);
    }

    private static void timeRuns() throws Exception {
        Legion legion = fresh();
        legion.slot(0).life = 0.5F;
        legion.slot(1).life = 0.5F;
        legion.slot(2).life = 0;
        legion.slot(2).wait = 40;
        legion.slot(2).locked = true;
        legion.lock(SLIME, 40);
        boolean[] out = new boolean[ShadowRules.MAX_SLOTS];
        out[1] = true;
        legion.pass(20, out);
        same(true, legion.slot(0).life > 0.5F);
        same(0.5F, legion.slot(1).life);
        same(20, legion.slot(2).wait);
        same(20, legion.lockOf(SLIME));
        legion.pass(20, out);
        same(false, legion.slot(2).locked);
        same(1F, legion.slot(2).life);
        same(0, legion.lockOf(SLIME));
        for (int i = 0; i < 200; i++) legion.pass(20, out);
        same(1F, legion.slot(0).life);
    }

    private static void travels() {
        CompoundTag look = new CompoundTag();
        look.putInt("Size", 3);
        LegionPayload.Creature zombie = new LegionPayload.Creature(ZOMBIE, 20, 3, 500, false, 60, 1200, 0, 7, look);
        List<LegionPayload.Creature> book = new ArrayList<>();
        for (int i = 0; i < 4096; i++) {
            book.add(new LegionPayload.Creature(ResourceLocation.fromNamespaceAndPath("um_mod_de_nome_comprido", "criatura_de_nome_comprido_" + i), 20, 3, 500, true, 60, 1200, 5, 1, new CompoundTag()));
        }
        LegionPayload payload = new LegionPayload(1.5F, List.of(Optional.of(zombie), Optional.empty()), Optional.of(book), true);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        LegionPayload.STREAM_CODEC.encode(buffer, payload);
        int bytes = buffer.readableBytes();
        System.out.println("A maior coleção que a configuração deixa ocupa " + bytes + " bytes na rede.");
        same(true, bytes < 1024 * 1024);
        same(payload, LegionPayload.STREAM_CODEC.decode(buffer));
        same(0, buffer.readableBytes());

        LegionStatePayload state = new LegionStatePayload(2, List.of(new LegionStatePayload.Place(LegionStatePayload.LOCKED, 0, 72_000), new LegionStatePayload.Place(LegionStatePayload.OUT, 0.7F, 0)));
        LegionStatePayload.STREAM_CODEC.encode(buffer, state);
        same(state, LegionStatePayload.STREAM_CODEC.decode(buffer));
        LegionStatePayload later = new LegionStatePayload(2, List.of(new LegionStatePayload.Place(LegionStatePayload.LOCKED, 0, 71_000), new LegionStatePayload.Place(LegionStatePayload.OUT, 0.699F, 0)));
        same(true, later.looksLike(state));
        same(false, new LegionStatePayload(1, state.places()).looksLike(state));
    }

    private static void same(Object expected, Object found) {
        checks++;
        if (!Objects.equals(expected, found)) throw new AssertionError("esperava " + expected + ", veio " + found);
    }
}
