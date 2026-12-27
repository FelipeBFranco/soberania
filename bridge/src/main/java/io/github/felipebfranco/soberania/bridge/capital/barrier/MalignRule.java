package io.github.felipebfranco.soberania.bridge.capital.barrier;

/** Who the barrier burns. Nothing of the game in here: {@link BarrierJudge} asks the questions, this decides. */
final class MalignRule {
    enum Verdict {
        PLAYER(false, "é um jogador"),
        OURS(false, "é gente da casa, ou está na lista barreira_ignora"),
        PEACEFUL(false, "não é hostil, ou é neutra e não está atacando ninguém"),
        OWNED(false, "é de um jogador"),
        RIDDEN(false, "está com um jogador montado nela, ou montada num jogador"),
        LISTED(true, "está na lista barreira_vaporiza"),
        HOSTILE(true, "é hostil por natureza"),
        ATTACKING(true, "é neutra, mas chegou atacando alguém");

        final boolean malign;
        final String why;

        Verdict(boolean malign, String why) {
            this.malign = malign;
            this.why = why;
        }

        /** Hostile, and in only because of a player: looked at again now and then, in case it is let go. */
        boolean isGuest() {
            return this == OWNED || this == RIDDEN;
        }
    }

    /** What there is to know about somebody. The answers that cost more are only asked for when they matter. */
    interface Suspect {
        boolean isPlayer();

        /** Of the house, or in the list of those to leave alone. */
        boolean isOurs();

        /** In the list of those to burn whatever the game says of them. */
        boolean isListed();

        /** Marked by the game as an enemy of players. */
        boolean isEnemy();

        /** Of the category of the monsters, where some mods put everything they have. */
        boolean isMonster();

        /** One of those who only fight when provoked. */
        boolean isNeutral();

        /** A golem, a villager: it fights to protect. */
        boolean isGuardian();

        /** Its target right now is a person: a player, a villager, a citizen. */
        boolean isAttackingPeople();

        /** A player is at the end of the line of its masters. */
        boolean isOwned();

        boolean isRidden();
    }

    private MalignRule() {}

    /** Dangerous by itself, before asking whose it is. */
    static boolean isHostileByNature(Suspect who) {
        return who.isListed() || who.isEnemy() || who.isMonster() && !who.isNeutral();
    }

    /** @param comingIn whether it is crossing the wall now: a neutral creature provoked inside is a matter for whoever provoked it */
    static Verdict judge(Suspect who, boolean comingIn) {
        if (who.isPlayer()) return Verdict.PLAYER;
        if (who.isOurs()) return Verdict.OURS;
        boolean hostile = isHostileByNature(who);
        if (!hostile && !(comingIn && !who.isGuardian() && who.isAttackingPeople())) return Verdict.PEACEFUL;
        if (who.isOwned()) return Verdict.OWNED;
        if (who.isRidden()) return Verdict.RIDDEN;
        return who.isListed() ? Verdict.LISTED : hostile ? Verdict.HOSTILE : Verdict.ATTACKING;
    }
}
