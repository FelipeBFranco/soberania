package io.github.felipebfranco.soberania.bridge.client.tools3d;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.tiers.ToolMode;
import io.github.felipebfranco.soberania.bridge.tiers.ToolPower;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Under the name of each tool, what it does. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ToolTips {
    private ToolTips() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        // Its own powers one by one. Those that come from the metals below are only named, unless Shift asks for more.
        List<Component> lines = new ArrayList<>();
        MutableComponent others = Component.empty();
        boolean switches = false;
        for (ToolPower power : ToolPower.values()) {
            if (!power.in(event.getItemStack()) || power == ToolPower.AREA && ToolPower.WIDE.in(event.getItemStack())) continue;
            String key = "soberania.poder." + power.id;
            MutableComponent line = Component.translatable(key).withStyle(ChatFormatting.GOLD);
            Component state = ToolMode.state(event.getItemStack(), power);
            if (state != null) line.append(" ").append(state);
            switches |= state != null;
            if (power.isInheritedBy(event.getItemStack()) && !event.getFlags().hasShiftDown()) {
                if (!others.getSiblings().isEmpty()) others.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
                others.append(line);
            } else lines.add(line.append(Component.literal(": ").append(Component.translatable(key + ".texto")).withStyle(ChatFormatting.GRAY)));
        }
        if (!others.getSiblings().isEmpty()) {
            lines.add(others);
            lines.add(Component.translatable("soberania.poder.mais").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (switches) lines.add(Component.translatable("soberania.poder.como_troca").withStyle(ChatFormatting.DARK_GRAY));
        if (!lines.isEmpty()) event.getToolTip().addAll(1, lines);
    }
}
