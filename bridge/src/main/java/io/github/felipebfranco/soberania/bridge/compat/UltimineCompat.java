package io.github.felipebfranco.soberania.bridge.compat;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** FTB Ultimine breaks many blocks by itself while its key is held: two ways of doing so at once would dig far more than anyone asked for. */
public final class UltimineCompat {
    /** FTBUltimine.getInstance(), its getOrCreatePlayerData(player), and isPressed() of what that gives. */
    @Nullable private static MethodHandle instance, data, pressed;

    static {
        if (ModList.get().isLoaded("ftbultimine")) {
            try {
                Class<?> mod = Class.forName("dev.ftb.mods.ftbultimine.FTBUltimine"), player = Class.forName("dev.ftb.mods.ftbultimine.FTBUltiminePlayerData");
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                instance = lookup.findStatic(mod, "getInstance", MethodType.methodType(mod));
                data = lookup.findVirtual(mod, "getOrCreatePlayerData", MethodType.methodType(player, Player.class));
                pressed = lookup.findVirtual(player, "isPressed", MethodType.methodType(boolean.class));
            } catch (ReflectiveOperationException e) {
                LogUtils.getLogger().warn("FTB Ultimine changed: the area of the kingdom's tools no longer knows when it is in use", e);
            }
        }
    }

    private UltimineCompat() {}

    public static boolean isInUse(Player player) {
        if (pressed == null) return false;
        try {
            return (boolean) pressed.invoke(data.invoke(instance.invoke(), player));
        } catch (Throwable e) {
            return false;
        }
    }
}
