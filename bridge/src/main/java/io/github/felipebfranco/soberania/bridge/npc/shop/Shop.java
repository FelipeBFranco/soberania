package io.github.felipebfranco.soberania.bridge.npc.shop;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What the NPC of the same id trades: {@code data/<ns>/shops/<id>.json}, written by {@code tools/comercio}.
 *
 * @param purse bronze coins it pays to each player in a day
 * @param sells what the player can buy
 * @param buys  what the player can sell
 */
public record Shop(int purse, List<Good> sells, List<Good> buys) {
    public static final Codec<Shop> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.intRange(0, 1_000_000).optionalFieldOf("purse", 0).forGetter(Shop::purse),
        goods().optionalFieldOf("sells", List.of()).forGetter(Shop::sells),
        goods().optionalFieldOf("buys", List.of()).forGetter(Shop::buys)
    ).apply(i, Shop::new));

    /**
     * @param stack one lot
     * @param price of the lot, in bronze coins
     * @param quota lots per player and day: the stock when the NPC sells, how many at full price when it buys
     * @param group heading it is listed under
     * @param id    tells apart two goods of the same item
     */
    public record Good(ItemStack stack, int price, int quota, String group, Optional<String> id) {
        static final Codec<Good> CODEC = RecordCodecBuilder.create(i -> i.group(
            ItemStack.CODEC.fieldOf("item").forGetter(Good::stack),
            Codec.intRange(1, 1_000_000).fieldOf("price").forGetter(Good::price),
            Codec.intRange(1, 999).fieldOf("quota").forGetter(Good::quota),
            Codec.STRING.optionalFieldOf("group", "").forGetter(Good::group),
            Codec.STRING.optionalFieldOf("id").forGetter(Good::id)
        ).apply(i, Good::new));

        String key() {
            String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            return id.map(name -> item + "#" + name).orElse(item);
        }
    }

    private static Map<ResourceLocation, Shop> all = Map.of();
    /** The daily quota of everything somebody buys. Two stalls that buy the same thing share it. */
    private static Map<String, Integer> quotas = Map.of();

    public static void replace(Map<ResourceLocation, Shop> shops) {
        Map<String, Integer> found = new HashMap<>();
        for (Shop shop : shops.values()) for (Good good : shop.buys) found.merge(good.key(), good.quota(), Math::max);
        all = shops;
        quotas = Map.copyOf(found);
    }

    public static @Nullable Shop of(ResourceLocation npc) {
        return all.get(npc);
    }

    static @Nullable Integer quota(String key) {
        return quotas.get(key);
    }

    /** One good whose mod is gone is left out; the rest of the stall opens. */
    private static Codec<List<Good>> goods() {
        return Codec.of(Good.CODEC.listOf(), new Decoder<>() {
            @Override
            public <T> DataResult<Pair<List<Good>, T>> decode(DynamicOps<T> ops, T input) {
                return ops.getStream(input).map(stream -> {
                    List<Good> goods = new ArrayList<>();
                    stream.forEach(entry -> Good.CODEC.parse(ops, entry)
                        .resultOrPartial(error -> SoberaniaBridge.LOG.warn("[shops] left out: {}", error)).ifPresent(goods::add));
                    return Pair.of(List.copyOf(goods), ops.empty());
                });
            }
        });
    }
}
