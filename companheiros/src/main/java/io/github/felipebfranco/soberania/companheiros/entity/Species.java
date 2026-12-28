package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;

import java.util.EnumSet;
import java.util.Set;

/**
 * What sets one companion apart from another. Scale, seat and gait speeds (blocks per second at normal playback) come
 * from {@code arte/gerar.py}.
 */
public enum Species {
    LYCANROC("lycanroc", Voice.DOG, 0.95F, 3, 8, 1.0F, 1.7F, 1.2F, 50, 4, 0.27, new Ride(0.28F, 0.92F, 1.49F, -0.13F), 1.33F, 6.21F, false, 0xD9B99B, 0x4A443E,
        new Might(160, 12, 4, 18, 24, 9000)),
    ARCANINE("arcanine", Voice.DOG, 0.7F, 4, 8, 1.2F, 1.95F, 1.05F, 70, 8, 0.26, new Ride(0.26F, 0.68F, 1.54F, 0.01F), 1.18F, 6.26F, false, 0xE86F2C, 0xF6D9A8,
        new Might(220, 16, 6, 16, 28, 10000)),
    NINETALES("ninetales", Voice.FOX, 0.8F, 3, 8, 0.95F, 1.95F, 1.2F, 40, 2, 0.28, new Ride(0.32F, 0.76F, 1.5F, -0.14F), 1.27F, 5.62F, false, 0xF3E27A, 0xD9602B,
        new Might(140, 10, 4, 15, 30, 9000)),
    ESPEON("espeon", Voice.CAT, 1.0F, 3, 4, 0.5F, 0.9F, 0.62F, 20, 0, 0.28, null, 0.68F, 3.2F, true, 0xDB96D3, 0x2A3468,
        new Might(100, 12, 4, 11, 22, 6000)),
    UMBREON("umbreon", Voice.FOX, 1.1F, 3, 4, 0.5F, 0.9F, 0.66F, 20, 0, 0.3, null, 0.72F, 3.41F, true, 0x2B2F36, 0xF7E03A,
        new Might(130, 14, 4, 12, 16, 6000)),
    LITTEN("litten", Voice.CAT, 1.25F, 3, 4, 0.5F, 0.9F, 0.8F, 20, 0, 0.29, null, 0.45F, 2.27F, false, 0x2C2F38, 0xDE3B2B,
        new Might(100, 14, 4, 12, 20, 6000)),
    OKAMI("okami", Voice.DOG, 0.85F, 0, 0, 0.9F, 1.7F, 1.05F, 80, 8, 0.3, null, 1.06F, 6.84F, true, 0xFBF8F1, 0xD42A1E,
        new Might(400, 18, 8, 24, 10, 60000));

    /** Movement speed (an average horse has 0.225), jump strength (an average horse has 0.7) and the seat: how high and how far forward. */
    public record Ride(float speed, float jump, float seat, float seatForward) {}

    /**
     * What it becomes once tamed: life, armor, toughness, bite, its own blow (for the Okami, each sword) and the power it is born with,
     * which Tensura makes grow. The life in the wild is the other one, so that nobody has to beat a monster to feed it.
     */
    public record Might(double health, double armor, double toughness, double bite, double blow, double power) {}

    /** Sounds the game already has. */
    public enum Voice {
        DOG(SoundEvents.WOLF_AMBIENT, SoundEvents.WOLF_PANT, SoundEvents.WOLF_HURT, SoundEvents.WOLF_DEATH, "comida_de_canino"),
        FOX(SoundEvents.FOX_AMBIENT, SoundEvents.FOX_SNIFF, SoundEvents.FOX_HURT, SoundEvents.FOX_DEATH, "comida_de_canino"),
        CAT(SoundEvents.CAT_STRAY_AMBIENT, SoundEvents.CAT_PURREOW, SoundEvents.CAT_HURT, SoundEvents.CAT_DEATH, "comida_de_felino");

        final SoundEvent wild, tame, hurt, death;
        final TagKey<Item> food;

        Voice(SoundEvent wild, SoundEvent tame, SoundEvent hurt, SoundEvent death, String food) {
            this.wild = wild;
            this.tame = tame;
            this.hurt = hurt;
            this.death = death;
            this.food = TagKey.create(Registries.ITEM, SoberaniaCompanheiros.id(food));
        }
    }

    private final String id;
    final Voice voice;
    final float pitch;
    /** One feeding in this many tames it; 0 for the Okami, that food does not tame. */
    final int tameOneIn;
    private final int oneIn;
    private final float width, height, scale;
    final double health, armor, speed;
    final Ride ride;
    final float walkPace, runPace;
    private final boolean glows;
    private final int eggBack, eggSpots;
    private final Might might;
    private final TagKey<Biome> home;

    Species(String id, Voice voice, float pitch, int tameOneIn, int oneIn, float width, float height, float scale, double health, double armor, double speed,
            Ride ride, float walkPace, float runPace, boolean glows, int eggBack, int eggSpots, Might might) {
        this.id = id;
        this.voice = voice;
        this.pitch = pitch;
        this.tameOneIn = tameOneIn;
        this.oneIn = oneIn;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.health = health;
        this.armor = armor;
        this.speed = speed;
        this.ride = ride;
        this.walkPace = walkPace;
        this.runPace = runPace;
        this.glows = glows;
        this.eggBack = eggBack;
        this.eggSpots = eggSpots;
        this.might = might;
        home = TagKey.create(Registries.BIOME, SoberaniaCompanheiros.id("nasce/" + id));
    }

    /** Those that are born loose in the world. The Okami only comes from its temple. */
    public static Set<Species> wild() {
        return EnumSet.complementOf(EnumSet.of(OKAMI));
    }

    public String id() {
        return id;
    }

    /** Defaults; the config has the last word. */
    public Might might() {
        return might;
    }

    /** The biomes where it lives. */
    public TagKey<Biome> home() {
        return home;
    }

    /** Default rarity: one in this many chunks of its biomes takes it. */
    public int oneIn() {
        return oneIn;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    /** Size of the model as drawn; the paces and the seat already count it. */
    public float scale() {
        return scale;
    }

    /** Null if it carries nobody. */
    public Ride ride() {
        return ride;
    }

    /** Has a texture of the parts that shine in the dark. */
    public boolean glows() {
        return glows;
    }

    /** Has eyelids that move. */
    boolean blinks() {
        return this != OKAMI;
    }

    public int eggBack() {
        return eggBack;
    }

    public int eggSpots() {
        return eggSpots;
    }
}
