package io.github.felipebfranco.soberania.bridge.tiers;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** What a tool's owner turns on and off, all with the same gesture: each time, the next combination. A new tool has everything on. The tool keeps what is off, one bit for each: 1 smelting, 2 three by three, 4 five by five. */
public final class ToolMode {
    private ToolMode() {}

    private static int off(ItemStack stack) {
        return stack.getOrDefault(TierContent.OFF, 0);
    }

    /** Whether the ore it breaks comes out melted. */
    static boolean smelts(ItemStack stack) {
        return ToolPower.SMELT.in(stack) && (off(stack) & 1) == 0;
    }

    private static int widest(ItemStack stack) {
        return ToolPower.WIDE.in(stack) ? 2 : ToolPower.AREA.in(stack) ? 1 : 0;
    }

    /** Blocks to each side of the one aimed at. */
    static int reach(ItemStack stack) {
        return ToolRules.reach(widest(stack), off(stack));
    }

    /** What to tell its owner, or null when there is nothing to turn on or off. */
    static Component next(ItemStack stack) {
        boolean smelts = ToolPower.SMELT.in(stack);
        int widest = widest(stack);
        if (!smelts && widest == 0) return null;
        int off = ToolRules.nextMode(smelts, widest, off(stack));
        if (off == 0) stack.remove(TierContent.OFF);
        else stack.set(TierContent.OFF, off);
        MutableComponent text = Component.empty();
        if (smelts) text.append(Component.translatable("soberania.poder.funde")).append(" ").append(state(stack, ToolPower.SMELT));
        if (smelts && widest > 0) text.append("   ");
        if (widest > 0) text.append(Component.translatable("soberania.poder.area")).append(" ").append(state(stack, ToolPower.AREA));
        return text;
    }

    /** How it is now, in green, or in red when off. Null for a power nobody turns off. */
    public static MutableComponent state(ItemStack stack, ToolPower power) {
        return switch (power) {
            case SMELT -> smelts(stack) ? colored("ligado", true) : colored("desligado", false);
            case AREA, WIDE -> colored("area." + reach(stack), reach(stack) > 0);
            default -> null;
        };
    }

    private static MutableComponent colored(String key, boolean on) {
        return Component.translatable("soberania.poder." + key).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
    }
}
