package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import java.util.function.Predicate;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;

/** What the tools of the kingdom's metals do besides digging and cutting. A metal has its own powers and those of the metals below it. */
public enum ToolPower {
    SMELT("funde", RoyalMetal.STIFLERITA, ToolPower::isPickaxe, "O que tem picareta: o minério quebrado já sai fundido. Quem joga liga e desliga agachando e clicando com o botão direito."),
    ENGINE("motor", RoyalMetal.STIFLERITA, DiggerItem.class::isInstance, "Picareta, machado, pá e enxada: quanto mais se quebra sem parar, mais rápido fica."),
    FIRE("incendeia", RoyalMetal.STIFLERITA, ToolPower::isSword, "Espada: o golpe incendeia o alvo."),
    HAMMER("martelo", RoyalMetal.STIFLERITA, ToolPower::isSword, "Espada: o golpe especial tem mais dano, fura parte da armadura e arremessa.");

    public final String id;
    private final RoyalMetal from;
    private final Predicate<Item> tools;
    /** What the config file says about it. */
    final String words;

    ToolPower(String id, RoyalMetal from, Predicate<Item> tools, String words) {
        this.id = id;
        this.from = from;
        this.tools = tools;
        this.words = words;
    }

    /** Whether the tool has this power and the config lets it work. */
    public boolean in(ItemStack stack) {
        RoyalMetal metal = TierContent.metalOf(stack.getItem());
        return metal != null && metal.compareTo(from) >= 0 && tools.test(stack.getItem()) && BridgeConfig.TOOLS.on.get(this).get();
    }

    private static boolean isPickaxe(Item item) {
        return item instanceof PickaxeItem || item instanceof ManyTool;
    }

    private static boolean isSword(Item item) {
        return item instanceof SwordItem || item instanceof ManyTool many && many.isSword;
    }
}
