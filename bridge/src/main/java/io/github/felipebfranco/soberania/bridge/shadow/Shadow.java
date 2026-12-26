package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.vassal.VassalSoul;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What is kept of a creature the bearer killed, enough to raise it again with the strength it had: its kind, its look, its attributes and
 * its Tensura side.
 *
 * @param look       the creature's own data without anything about where it was, whom it knew or what it carried in its bags
 * @param attributes the ones that differ from its kind
 * @param blow       the damage of its own hit, or the simple one for a creature that never fought
 */
public record Shadow(ResourceLocation type, CompoundTag look, ListTag attributes, CompoundTag soul, float life, float blow, double ep, boolean boss, int kills) {
    public static final TagKey<EntityType<?>> REFUSED = TagKey.create(Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "sombra_recusada"));
    private static final TagKey<EntityType<?>> CLONES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("tensura", "clones"));

    /** Bytes of the look. Whatever is bigger loses its armor first, then everything but its kind. */
    private static final int MAX_LOOK = 6 * 1024;
    private static final int MAX_SOUL = 12 * 1024;
    private static final int MAX_ATTRIBUTES = 48;

    /** Never kept. Compared in lower case. */
    private static final Set<String> FORGOTTEN = Set.of("id", "pos", "motion", "rotation", "uuid", "customname", "customnamevisible", "health", "hurttime",
        "hurtbytimestamp", "deathtime", "absorptionamount", "attributes", "active_effects", "brain", "passengers", "tags", "neoforgedata", "neoforge:attachments",
        "manascorestorage", "owner", "owneruuid", "sitting", "tame", "items", "inventory", "offers", "gossips", "leash", "handdropchances", "armordropchances",
        "body_armor_drop_chance", "deathloottable", "deathloottableseed", "noai", "invul", "invulnerable", "persistencerequired", "canpickuploot", "fallflying",
        "sleepingx", "sleepingy", "sleepingz", "fire", "air", "onground", "falldistance", "portalcooldown", "ticksfrozen", "hasvisualfire", "glowing", "silent",
        "nogravity", "ignited", "fuse", "hasstung", "conversiontime", "strayconversiontime", "drownedconversiontime", "conversionplayer", "inwatertime",
        "timeinoverworld", "lifeticks", "listener", "anger", "angertime", "angryat", "johnny", "patrolling", "patrol_target", "patrolleader", "raidid", "wave",
        "canjoinraid", "inlove", "lovecause", "forcedage", "trusted", "team", "spellticks", "attachments", "dead");
    /** Places it used to live in. */
    private static final List<String> PLACES = List.of("home", "bound", "hive", "flower", "nest", "spawnpos", "spawn_pos", "ax", "ay", "az", "travelpos", "treasurepos");

    private static final Map<Class<?>, List<Field>> BOSS_BARS = new ConcurrentHashMap<>();

    public static ResourceLocation typeOf(LivingEntity creature) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(creature.getType());
    }

    /** Whether this creature can ever be a shadow. */
    public static boolean accepts(LivingEntity creature) {
        EntityType<?> type = creature.getType();
        return creature instanceof Mob && !type.is(REFUSED) && !type.is(CLONES) && type.canSummon();
    }

    /** Null when the creature cannot be read. */
    @Nullable
    public static Shadow capture(Mob creature) {
        ResourceLocation type = typeOf(creature);
        CompoundTag look = new CompoundTag();
        CompoundTag soul = new CompoundTag();
        try {
            creature.saveWithoutId(look);
            strip(look);
            if (size(look) > MAX_LOOK) {
                look.remove("ArmorItems");
                look.remove("HandItems");
                look.remove("body_armor_item");
            }
            if (size(look) > MAX_LOOK) look = new CompoundTag();
        } catch (RuntimeException | IOException e) {
            SoberaniaBridge.LOG.warn("The look of {} could not be read", type, e);
            look = new CompoundTag();
        }
        try {
            soul = VassalSoul.capture(creature);
            if (size(soul) > MAX_SOUL) soul.remove("skills");
        } catch (RuntimeException | IOException e) {
            SoberaniaBridge.LOG.warn("The soul of {} could not be read", type, e);
        }
        float life = creature.getMaxHealth();
        if (!Float.isFinite(life) || life <= 0) return null;
        return new Shadow(type, look, attributes(creature), soul, life, blow(creature, life), soul.getDouble("ep"), isBoss(creature), 1);
    }

    private static float blow(Mob creature, float life) {
        double own = creature.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 0 : creature.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return (float) (own > 0 && Double.isFinite(own) ? own : ShadowRules.simpleBlow(life));
    }

    static void strip(CompoundTag look) {
        for (String key : List.copyOf(look.getAllKeys())) {
            String low = key.toLowerCase(Locale.ROOT);
            boolean someone = look.get(key) instanceof IntArrayTag ints && ints.size() == 4;
            if (someone || FORGOTTEN.contains(low) || PLACES.stream().anyMatch(place -> place.length() == 2 ? low.equals(place) : low.startsWith(place))) look.remove(key);
        }
    }

    private static ListTag attributes(Mob creature) {
        AttributeSupplier usual = DefaultAttributes.hasSupplier(creature.getType()) ? DefaultAttributes.getSupplier(castType(creature)) : null;
        ListTag kept = new ListTag();
        for (Tag tag : creature.getAttributes().save()) {
            CompoundTag one = (CompoundTag) tag;
            boolean same = one.getList("modifiers", Tag.TAG_COMPOUND).isEmpty() && usual != null
                && BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(one.getString("id")))
                    .map(attribute -> usual.hasAttribute(attribute) && usual.getBaseValue(attribute) == one.getDouble("base")).orElse(true);
            if (!same && kept.size() < MAX_ATTRIBUTES) kept.add(one);
        }
        return kept;
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends LivingEntity> castType(Mob creature) {
        return (EntityType<? extends LivingEntity>) creature.getType();
    }

    private static int size(CompoundTag tag) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NbtIo.write(tag, new DataOutputStream(bytes));
        return bytes.size();
    }

    /** By the common tag, or by carrying a boss bar of its own. */
    public static boolean isBoss(Mob creature) {
        return creature.getType().is(Tags.EntityTypes.BOSSES) || !bossBars(creature.getClass()).isEmpty();
    }

    static List<Field> bossBars(Class<?> kind) {
        return BOSS_BARS.computeIfAbsent(kind, Shadow::findBossBars);
    }

    private static List<Field> findBossBars(Class<?> kind) {
        List<Field> found = new java.util.ArrayList<>();
        for (Class<?> c = kind; c != null && c != Mob.class; c = c.getSuperclass()) {
            try {
                for (Field field : c.getDeclaredFields()) {
                    if (BossEvent.class.isAssignableFrom(field.getType())) found.add(field);
                }
            } catch (LinkageError e) {
                // A class that names something of a mod that is not here: it still counts by the tag.
                SoberaniaBridge.LOG.debug("Could not look for a boss bar in {}", c.getName(), e);
            }
        }
        return found;
    }

    /** Of two of the same kind, the stronger one is kept. */
    public Shadow mergedWith(Shadow newer) {
        Shadow best = newer.score() > score() ? newer : this;
        return new Shadow(best.type, best.look, best.attributes, best.soul, best.life, best.blow, best.ep, best.boss, Math.min(1_000_000, kills + 1));
    }

    private double score() {
        return ep + life * 20;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("tipo", type.toString());
        if (!look.isEmpty()) tag.put("aparencia", look);
        if (!attributes.isEmpty()) tag.put("atributos", attributes);
        if (!soul.isEmpty()) tag.put("alma", soul);
        tag.putFloat("vida", life);
        tag.putFloat("golpe", blow);
        tag.putDouble("ep", ep);
        tag.putBoolean("chefe", boss);
        tag.putInt("mortes", kills);
        return tag;
    }

    @Nullable
    public static Shadow load(CompoundTag tag) {
        ResourceLocation type = ResourceLocation.tryParse(tag.getString("tipo"));
        float life = tag.getFloat("vida");
        if (type == null || !(life > 0)) return null;
        return new Shadow(type, tag.getCompound("aparencia"), tag.getList("atributos", Tag.TAG_COMPOUND), tag.getCompound("alma"), life,
            tag.getFloat("golpe"), tag.getDouble("ep"), tag.getBoolean("chefe"), Math.max(1, tag.getInt("mortes")));
    }
}
