package io.github.felipebfranco.soberania.bridge.adaptability;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** For testing: brings one of each creature to the world for an instant and writes down what Adaptability would take from it. */
final class AbsorbMeasure {
    private AbsorbMeasure() {}

    static List<Component> run(ServerLevel level) throws IOException {
        List<String> rows = new ArrayList<>(List.of("especie;ep;vale;habilidades;atributos (100% do que daria);peso;parte"));
        Map<String, Double> all = new TreeMap<>(), given = new TreeMap<>();
        Map<AbsorbRules.Weight, Integer> weights = new EnumMap<>(AbsorbRules.Weight.class);
        int kinds = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (type == EntityType.PLAYER || !type.canSummon()) continue;
            Entity entity = null;
            try {
                entity = type.create(level);
                if (!(entity instanceof LivingEntity living)) continue;
                living.moveTo(level.getSharedSpawnPos(), 0, 0);
                if (living instanceof Mob mob) mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.NATURAL, null);
                level.addFreshEntity(living);
                double worth = Math.clamp(Absorption.worthOf(living), 0, 1);
                AbsorbRules.Weight weight = Foes.weight(living);
                double part = Foes.part(living, false);
                Map<Holder<Attribute>, Double> gives = worth > 0 ? Absorption.worth(living, worth) : Map.of();
                StringBuilder row = new StringBuilder(EntityType.getKey(type) + ";" + Math.round(EnergyHelper.getBaseMaxEP(living)) + ";" + worth + ";"
                    + String.join(",", Absorption.abilitiesOf(living).stream().map(skill -> String.valueOf(skill.getRegistryName())).toList()) + ";");
                gives.forEach((attribute, amount) -> {
                    row.append(Absorption.id(attribute)).append('=').append(Math.round(amount * 100) / 100D).append(' ');
                    AbsorbRules.add(all, Absorption.id(attribute), amount);
                    AbsorbRules.add(given, Absorption.id(attribute), amount * part);
                });
                row.append(';').append(weight.title).append(';').append(part);
                if (!gives.isEmpty()) weights.merge(weight, 1, Integer::sum);
                rows.add(row.toString());
                if (!gives.isEmpty()) kinds++;
            } catch (RuntimeException | LinkageError e) {
                rows.add(EntityType.getKey(type) + ";erro;" + e);
                SoberaniaBridge.LOG.debug("{} could not be measured", EntityType.getKey(type), e);
            } finally {
                if (entity != null) entity.discard();
            }
        }
        Path file = FMLPaths.GAMEDIR.get().resolve("logs").resolve("adaptabilidade-medida.csv");
        Files.createDirectories(file.getParent());
        Files.write(file, rows);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Medidas " + kinds + " espécies que dão algo: " + weights.entrySet().stream()
            .map(one -> one.getValue() + " de peso " + one.getKey().title).collect(java.util.stream.Collectors.joining(", ")) + "."));
        lines.add(Component.literal("Uma de cada, sem dominar a habilidade e sem o teto do corpo (inteiras, entre parênteses):"));
        given.forEach((attribute, amount) -> lines.add(Component.literal("  " + attribute + " = " + Absorption.number(amount) + " (" + Absorption.number(all.get(attribute)) + ")")));
        lines.add(Component.literal("Lista completa em logs/adaptabilidade-medida.csv."));
        return lines;
    }
}
