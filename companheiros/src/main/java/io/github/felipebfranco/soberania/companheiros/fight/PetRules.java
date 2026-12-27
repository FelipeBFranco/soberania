package io.github.felipebfranco.soberania.companheiros.fight;

/** The arithmetic of the tamed companions: growing and meeting them in the wild. Knows nothing of the game. */
public final class PetRules {
    private PetRules() {}

    /** How much stronger than when it was tamed: a step for each time its power doubled, up to a limit. 0.1 is 10%. */
    public static double growth(double power, double birth, double step, double most) {
        if (birth <= 0 || power <= birth) return 0;
        return Math.min(most, step * Math.log(power / birth) / Math.log(2));
    }

    /** What a meal heals, in half hearts: as in the game, but never a crumb for who has a long life. */
    public static float meal(int nutrition, float most) {
        return Math.max(2 * nutrition, most * 0.15F);
    }

    /** Ticks of exploring until the next meeting, drawn between the two limits. draw goes from 0 to 1. */
    public static int untilMeeting(int leastMinutes, int mostMinutes, double draw) {
        int least = Math.min(leastMinutes, mostMinutes), most = Math.max(leastMinutes, mostMinutes);
        return (int) Math.round((least + (most - least) * draw) * 1200);
    }
}
