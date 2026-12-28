package io.github.felipebfranco.soberania.companheiros.compat;

import io.github.manasmods.tensura.util.EnergyHelper;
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

    /** Its power: the EP, which grows with what it kills. */
    public static double power(LivingEntity one) {
        return EnergyHelper.getBaseMaxEP(one);
    }

    public static void setPower(LivingEntity one, double power) {
        EnergyHelper.setBaseMaxEP(one, power);
    }
}
