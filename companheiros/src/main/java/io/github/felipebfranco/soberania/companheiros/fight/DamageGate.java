package io.github.felipebfranco.soberania.companheiros.fight;

/** What the blows of one side may take: so much a second, and a few seconds of it saved up while they cannot reach. */
public final class DamageGate {
    /** Seconds without hitting that still count. With this, coming and going costs nothing against standing far and shooting. */
    public static final double SAVED = 3;

    private double left;
    private long last = Long.MIN_VALUE;

    /** How much it lets through at this tick. */
    public double room(long tick, double perSecond) {
        double most = perSecond * SAVED;
        left = last == Long.MIN_VALUE ? most : Math.min(most, left + Math.max(0, tick - last) * perSecond / 20);
        last = tick;
        return left;
    }

    public void take(double damage) {
        left -= damage;
    }

    /** What a blow takes, never more than the limit of a blow, nor than what is left on each of these gates. */
    public static float allow(float damage, double mostPerHit, double... rooms) {
        double taken = Math.min(damage, mostPerHit);
        for (double room : rooms) taken = Math.min(taken, room);
        return (float) Math.max(0, taken);
    }
}
