package io.github.felipebfranco.soberania.bridge.tiers;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** The powers a tool's owner turns on and off, all with the same gesture: each time, the next combination. A new tool has them all on. */
public final class ToolMode {
    private static final List<ToolPower> SWITCHED = List.of(ToolPower.SMELT);

    private ToolMode() {}

    /** Whether the tool has the power and nobody turned it off, neither its owner nor the config. */
    public static boolean on(ItemStack stack, ToolPower power) {
        return power.in(stack) && (stack.getOrDefault(TierContent.OFF, 0) & 1 << SWITCHED.indexOf(power)) == 0;
    }

    private static List<ToolPower> of(ItemStack stack) {
        List<ToolPower> all = new ArrayList<>(SWITCHED);
        all.removeIf(power -> !power.in(stack));
        return all;
    }

    /** What to tell its owner, or null when there is nothing to turn on or off. */
    static Component next(ItemStack stack) {
        List<ToolPower> powers = of(stack);
        if (powers.isEmpty()) return null;
        // Counts in binary through the powers this tool has, from everything on to everything off.
        int count = 0, off = 0;
        for (int i = 0; i < powers.size(); i++) if (!on(stack, powers.get(i))) count |= 1 << i;
        count = (count + 1) % (1 << powers.size());
        for (int i = 0; i < powers.size(); i++) if ((count & 1 << i) != 0) off |= 1 << SWITCHED.indexOf(powers.get(i));
        if (off == 0) stack.remove(TierContent.OFF);
        else stack.set(TierContent.OFF, off);
        MutableComponent text = Component.empty();
        for (ToolPower power : powers) {
            if (!text.getSiblings().isEmpty()) text.append("   ");
            text.append(Component.translatable("soberania.poder." + power.id)).append(" ").append(state(stack, power));
        }
        return text;
    }

    /** "On" in green or "off" in red, or null for a power nobody turns off. */
    public static MutableComponent state(ItemStack stack, ToolPower power) {
        if (!SWITCHED.contains(power)) return null;
        boolean on = on(stack, power);
        return Component.translatable("soberania.poder." + (on ? "ligado" : "desligado")).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
    }
}
