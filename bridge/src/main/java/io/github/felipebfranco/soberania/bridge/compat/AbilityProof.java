package io.github.felipebfranco.soberania.bridge.compat;

import com.mojang.authlib.GameProfile;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Goes through every ability there is, with players and a cow made up for it: learning, training, mastering, turning on and off, forgetting,
 * learning from a book, from a master and from the Great Sage. Nothing may stop being a number, and learning may not take anything.
 * It leaves marks on the world (some abilities can only have one owner), so the command only exists with -Dsoberania.provas=true.
 */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID)
public final class AbilityProof {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbilityProof.class);
    private static final int PER_TICK = 4;
    private static final double[] SIZES = {10, 5_000_000};

    private static @Nullable AbilityProof running;

    private final ServerLevel level;
    private final Deque<ManasSkill> left = new ArrayDeque<>();
    private final List<String> broken = new ArrayList<>(), spent = new ArrayList<>(), thrown = new ArrayList<>();
    private final Map<String, int[]> tally = new TreeMap<>();
    private int total;

    private AbilityProof(ServerLevel level) {
        this.level = level;
        for (ManasSkill skill : SkillAPI.getSkillRegistry()) left.add(skill);
        total = left.size();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        if (!Boolean.getBoolean("soberania.provas")) return;
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("habilidades").requires(s -> s.hasPermission(4)).then(Commands.literal("prova").executes(c -> {
            running = new AbilityProof(c.getSource().getServer().overworld());
            c.getSource().sendSuccess(() -> Component.literal("Prova das habilidades: " + running.total + " no registro. O resultado sai no registro do servidor."), false);
            return 1;
        }))));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        AbilityProof proof = running;
        if (proof == null) return;
        for (int i = 0; i < PER_TICK && !proof.left.isEmpty(); i++) proof.prove(proof.left.poll());
        if (!proof.left.isEmpty()) return;
        running = null;
        proof.repairs();
        proof.report();
    }

    private void prove(ManasSkill skill) {
        for (double size : SIZES) {
            String much = size < 1000 ? " (quase sem energia)" : " (com muita energia)";
            FakePlayer one = somebody(size);
            boolean learned = step("aprender" + much, skill, one, true, () -> SkillHelper.learnSkill(one, skill.createDefaultInstance()));
            if (learned) {
                ManasSkillInstance own = SkillAPI.getSkillsFrom(one).getSkill(skill).orElse(null);
                if (own != null) {
                    step("dominar" + much, skill, one, false, () -> {
                        own.addMasteryPoint(one);
                        own.setMastery(own.getMaxMastery());
                        return true;
                    });
                    step("ligar e desligar" + much, skill, one, false, () -> {
                        if (!own.canBeToggled(one)) return false;
                        own.setToggled(true);
                        own.onToggleOn(one);
                        if (own.canTick(one)) own.onTick(one);
                        own.setToggled(false);
                        own.onToggleOff(one);
                        return true;
                    });
                    step("esquecer" + much, skill, one, false, () -> {
                        SkillAPI.getSkillsFrom(one).forgetSkill(skill);
                        return true;
                    });
                }
            }
            if (skill instanceof TensuraSkill trained) {
                FakePlayer pupil = somebody(size);
                step("treinar" + much, skill, pupil, true, () -> {
                    ManasSkillInstance fresh = skill.createDefaultInstance();
                    fresh.setMastery(-1);
                    if (!SkillAPI.getSkillsFrom(pupil).learnSkill(fresh)) return false;
                    ManasSkillInstance own = SkillAPI.getSkillsFrom(pupil).getSkill(skill).orElse(fresh);
                    return trained.addLearnPoint(own, pupil, 0, 5);
                });
            }
            FakePlayer reader = somebody(size);
            step("livro" + much, skill, reader, true, () -> "SUCCESS".equals(String.valueOf(call("com.sjyueluo.tensura_skill_books.util.SkillGrantCompat", "grantSkill", reader, skill))));
            FakePlayer sage = somebody(size);
            step("Grande Sábio" + much, skill, sage, true, () -> {
                ManasSkillInstance half = skill.createDefaultInstance();
                half.getOrCreateTag().putBoolean("NoMagiculeCost", true);
                if (!SkillAPI.getSkillsFrom(sage).learnSkill(half)) return false;
                call("dev.dedek.greatsage.server.AnalysisManager", "start", sage, String.valueOf(skill.getRegistryName()));
                boolean started = !((java.util.Collection<?>) call("dev.dedek.greatsage.server.AnalysisManager", "analysedSkills", sage)).isEmpty();
                call("dev.dedek.greatsage.server.AnalysisManager", "cancel", sage);
                return started;
            });
        }
        Cow cow = new Cow(EntityType.COW, level);
        step("ensinar a um súdito", skill, cow, true, () -> (boolean) call("com.trbeyond.tensura_better_subs.entity.IExpandedSkillAcquisition", "grantSkill", cow, skill));
    }

    private FakePlayer somebody(double size) {
        UUID id = UUID.randomUUID();
        FakePlayer player = new FakePlayer(level, new GameProfile(id, "Prova"));
        player.moveTo(0, level.getMaxBuildHeight() + 50, 0);
        EnergyHelper.setMaxMagicule(player, size);
        EnergyHelper.setMaxAura(player, size);
        IExistence existence = TensuraStorages.getExistenceFrom(player);
        existence.setMagicule(EnergyHelper.getMaxMagicule(player));
        existence.setAura(EnergyHelper.getMaxAura(player));
        return player;
    }

    private interface Step {
        boolean run() throws Throwable;
    }

    /** Whether it went through: refused is an answer too. */
    private boolean step(String what, ManasSkill skill, LivingEntity who, boolean free, Step step) {
        int[] count = tally.computeIfAbsent(what, key -> new int[3]);
        double[] before = energy(who);
        int refused = SoundEnergy.refused();
        boolean done = false;
        try {
            done = step.run();
            count[done ? 0 : 1]++;
        } catch (Throwable e) {
            Throwable why = e instanceof InvocationTargetException wrapped ? wrapped.getCause() : e;
            count[2]++;
            thrown.add(what + " | " + skill.getRegistryName() + " | " + why);
        }
        double[] after = energy(who);
        for (int i = 0; i < after.length; i++) {
            if (!Double.isFinite(after[i])) broken.add(what + " | " + skill.getRegistryName() + " | " + NAMES[i] + " = " + after[i]);
            else if (free && after[i] < before[i]) spent.add(what + " | " + skill.getRegistryName() + " | " + NAMES[i] + " " + before[i] + " -> " + after[i]);
        }
        if (SoundEnergy.refused() != refused) broken.add(what + " | " + skill.getRegistryName() + " | a trava teve de recusar um número");
        return done;
    }

    private static final String[] NAMES = {"magículas", "aura", "magículas máximas", "aura máxima", "EP", "EP máximo", "EP ganho", "energia da alma", "vida"};

    private static double[] energy(LivingEntity who) {
        IExistence existence = TensuraStorages.getExistenceFrom(who);
        double soul = 0;
        try {
            Object storage = call("io.github.Memoires.mysticism.storage.MysticismStorages", "getSoulEnergyFrom", who);
            if (storage != null) soul = (double) storage.getClass().getMethod("getSoulEnergy").invoke(storage);
        } catch (Throwable e) {
            // Without Mysticism there is none.
        }
        return new double[] {existence.getMagicule(), existence.getAura(), who.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE), who.getAttributeBaseValue(TensuraAttributes.MAX_AURA),
            existence.getEP(), EnergyHelper.getMaxEP(who), existence.getGainedEP(), soul, who.getHealth()};
    }

    /** None of these is something the bridge is compiled with. */
    private static Object call(String type, String name, Object... with) throws Throwable {
        search:
        for (Method method : Class.forName(type).getDeclaredMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != with.length) continue;
            for (int i = 0; i < with.length; i++) if (!method.getParameterTypes()[i].isInstance(with[i])) continue search;
            method.setAccessible(true);
            return method.invoke(null, with);
        }
        throw new NoSuchMethodException(type + "." + name);
    }

    /** Somebody who was already saved broken comes back with numbers. */
    private void repairs() {
        FakePlayer hurt = somebody(5_000);
        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        TensuraStorages.getExistenceFrom(hurt);
        io.github.manasmods.tensura.storage.ep.ExistenceStorage storage = (io.github.manasmods.tensura.storage.ep.ExistenceStorage) TensuraStorages.getExistenceFrom(hurt);
        storage.save(saved);
        saved.putDouble("magicule", Double.NaN);
        saved.putDouble("aura", Double.POSITIVE_INFINITY);
        saved.putDouble("gainedEP", Double.NaN);
        storage.load(saved);
        net.minecraft.nbt.CompoundTag base = hurt.getAttribute(TensuraAttributes.MAX_MAGICULE).save();
        base.putDouble("base", Double.NaN);
        hurt.getAttribute(TensuraAttributes.MAX_MAGICULE).load(base);
        boolean hurtBefore = !Double.isFinite(storage.getMagicule()) && !Double.isFinite(storage.getAura()) && Double.isNaN(hurt.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE));
        List<String> repaired = SoundEnergy.repair(hurt);
        double[] after = energy(hurt);
        for (int i = 0; i < after.length; i++) if (!Double.isFinite(after[i])) broken.add("reparo ao entrar | " + NAMES[i] + " = " + after[i]);
        if (!hurtBefore) broken.add("reparo ao entrar | a prova não conseguiu gravar o estrago");
        if (!SoundEnergy.repair(hurt).isEmpty()) broken.add("reparo ao entrar | não bastou uma vez");
        LOGGER.info("reparo ao entrar: {} -> magículas {} de {}, aura {} de {}", repaired, after[0], after[2], after[1], after[3]);
    }

    private void report() {
        tally.forEach((what, count) -> LOGGER.info("{}: {} feitas, {} recusadas, {} com erro", what, count[0], count[1], count[2]));
        thrown.forEach(line -> LOGGER.info("erro: {}", line));
        spent.forEach(line -> LOGGER.info("GASTOU: {}", line));
        broken.forEach(line -> LOGGER.info("QUEBROU: {}", line));
        LOGGER.info("PROVA DAS HABILIDADES: {} habilidades, {} valores quebrados, {} gastos ao aprender, {} passos com erro.", total, broken.size(), spent.size(), thrown.size());
    }
}
