package io.github.felipebfranco.soberania.bridge.tiers;

/**
 * The kingdom's three metals, from the weakest to the strongest, with every number of their gear in one place.
 * The ladder starts next to Tensura's pure magisteel and ends just above its hihi'irokane.
 */
public enum RoyalMetal {
    STIFLERITA("stiflerita", new Tool(4500, 22, 32, 30), new Armor(8, 11, 13, 8, 7, 0.15F, 45), new Perks(4, 0.05, false, false)),
    VELARITA("velarita", new Tool(7000, 28, 54, 40), new Armor(11, 14, 16, 11, 9, 0.2F, 60), new Perks(6, 0.10, true, false)),
    SOBERANIO("soberanio", new Tool(9999, 40, 82, 50), new Armor(13, 16, 18, 13, 11, 0.25F, 80), new Perks(10, 0.15, true, true));

    /** Bonus damage is what the tier adds to the tool's own: a sword hits for this plus four. */
    public record Tool(int uses, float speed, float damage, int enchantment) {}

    /** Knockback resistance is per piece; wear multiplies the usual durability of each piece. */
    public record Armor(int boots, int leggings, int chestplate, int helmet, float toughness, float knockback, int wear) {
        public int total() {
            return boots + leggings + chestplate + helmet;
        }
    }

    /** Life from the chestplate and speed from the leggings; the elements are for whoever is at home in the water and on rough ground; the last one is the metal of kings. */
    public record Perks(double life, double speed, boolean elements, boolean sovereign) {}

    /** The tool of the Crown Alloy, all in one. */
    public static final Tool CROWN = new Tool(9999, 50, 84, 60);

    public final String id;
    public final Tool tool;
    public final Armor armor;
    public final Perks perks;

    RoyalMetal(String id, Tool tool, Armor armor, Perks perks) {
        this.id = id;
        this.tool = tool;
        this.armor = armor;
        this.perks = perks;
    }
}
