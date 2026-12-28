package io.github.felipebfranco.soberania.bridge.tiers;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * While an area is being broken, what the mods add to the enchantments of the tool is asked once, and not dozens of times for each block:
 * nothing changes it between one block and the next, and each answer goes through everything the player wears.
 */
public final class AreaEnchantments {
    private record Level(Holder<Enchantment> enchantment, int own) {}

    private static final Map<Level, Integer> LEVELS = new HashMap<>();
    /** The game's screens ask the same from another thread. */
    private static volatile Thread worker;
    private static ItemStack tool = ItemStack.EMPTY;
    private static ItemEnchantments own, all;

    private AreaEnchantments() {}

    static void begin(ItemStack held) {
        tool = held;
        own = held.getTagEnchantments();
        all = null;
        LEVELS.clear();
        worker = Thread.currentThread();
    }

    static void end() {
        worker = null;
        tool = ItemStack.EMPTY;
        own = all = null;
        LEVELS.clear();
    }

    /** The game passes copies of the tool around, and they share the very same enchantments. */
    private static boolean isTool(ItemStack stack) {
        return Thread.currentThread() == worker && stack.getItem() == tool.getItem() && stack.getTagEnchantments() == own;
    }

    public static ItemEnchantments all(ItemEnchantments asked, ItemStack stack) {
        return isTool(stack) && asked == own ? all : null;
    }

    public static void keep(ItemEnchantments asked, ItemStack stack, ItemEnchantments answer) {
        if (isTool(stack) && asked == own) all = answer;
    }

    public static Integer level(int asked, ItemStack stack, Holder<Enchantment> enchantment) {
        return isTool(stack) ? LEVELS.get(new Level(enchantment, asked)) : null;
    }

    public static void keep(int asked, ItemStack stack, Holder<Enchantment> enchantment, int answer) {
        if (isTool(stack)) LEVELS.put(new Level(enchantment, asked), answer);
    }
}
