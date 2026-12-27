package io.github.felipebfranco.soberania.companheiros.compat;

import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Only touched when Tensura is installed. */
public final class TensuraCompat {
    private TensuraCompat() {}

    /** Whose subject or summon this is. */
    @Nullable
    public static UUID master(LivingEntity subject) {
        return SubordinateHelper.getSubordinateOwnerUUID(subject);
    }
}
