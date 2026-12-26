package io.github.felipebfranco.soberania.bridge.nations;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Whose coin it is. One item serves every nation; this is what tells them apart, and it carries all the client needs to draw it. */
public record NationCoin(int nation, String nationName, String singular, int color) {
    public static final Codec<NationCoin> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.fieldOf("nation").forGetter(NationCoin::nation),
        Codec.STRING.fieldOf("nation_name").forGetter(NationCoin::nationName),
        Codec.STRING.fieldOf("singular").forGetter(NationCoin::singular),
        Codec.INT.fieldOf("color").forGetter(NationCoin::color)
    ).apply(i, NationCoin::new));

    public static final StreamCodec<ByteBuf, NationCoin> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, NationCoin::nation,
        ByteBufCodecs.STRING_UTF8, NationCoin::nationName,
        ByteBufCodecs.STRING_UTF8, NationCoin::singular,
        ByteBufCodecs.INT, NationCoin::color,
        NationCoin::new);

    public static ItemStack of(Nation nation, int count) {
        ItemStack stack = new ItemStack(SoberaniaContent.NATION_COIN.get(), count);
        stack.set(SoberaniaContent.COIN_OF.get(), new NationCoin(nation.id, nation.name, nation.coin, nation.color));
        return stack;
    }

    public static boolean is(ItemStack stack, int nation) {
        NationCoin coin = stack.get(SoberaniaContent.COIN_OF.get());
        return coin != null && coin.nation() == nation;
    }

    /** The item itself: only its name and tooltip are special. */
    public static final class CoinItem extends Item {
        public CoinItem(Properties properties) {
            super(properties);
        }

        @Override
        public Component getName(ItemStack stack) {
            NationCoin coin = stack.get(SoberaniaContent.COIN_OF.get());
            if (coin == null) return super.getName(stack);
            return Component.literal(Character.toUpperCase(coin.singular().charAt(0)) + coin.singular().substring(1) + " de " + coin.nationName());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Dinheiro de fora. O emissário aceita, e o cambista da Capital troca.").withStyle(ChatFormatting.GRAY));
        }
    }
}
