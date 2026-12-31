package io.github.felipebfranco.soberania.bridge.capital.passage;

/** The passage to the capital, without the game: ten counts, one passage, and only real harm breaks it. */
public final class PassageRulesTest {
    private static int checks;

    public static void main(String[] args) {
        for (int seconds : new int[] {3, 10, 17, 120}) time(seconds * PassageRules.SECOND, seconds);
        harm();
        body();
        System.out.println("Passagem: " + checks + " verificações, todas certas.");
    }

    private static void time(int lasts, int seconds) {
        int counts = 0, dissolving = 0, passage = -1, last = seconds + 1;
        for (int age = 0; passage < 0; age++) {
            if (PassageRules.isCount(age, lasts)) {
                counts++;
                check(PassageRules.secondsLeft(age, lasts) == last - 1, "a conta desce de um em um, em " + age);
                last = PassageRules.secondsLeft(age, lasts);
            }
            if (PassageRules.startsDissolving(age, lasts)) dissolving = age;
            if (PassageRules.arrives(age, lasts)) passage = age;
        }
        check(counts == seconds && last == 1, "uma conta por segundo, até o 1");
        check(passage == lasts, "a passagem é na hora certa");
        check(passage - dissolving == PassageRules.DISSOLVES, "o corpo tem o tempo inteiro para se desfazer");
    }

    private static void harm() {
        check(PassageRules.isHurt(20, 20, 19.5, 20), "perdeu vida");
        check(!PassageRules.isHurt(20, 20, 20, 20), "não perdeu nada");
        check(!PassageRules.isHurt(10, 20, 12, 20), "recuperou vida");
        check(!PassageRules.isHurt(40, 40, 20, 20), "tirou a armadura que dava vida");
        check(PassageRules.isHurt(40, 40, 15, 20), "tirou a armadura e apanhou");
        check(!PassageRules.isHurt(10, 40, 10, 20), "o teto caiu e nem encostou na vida");
        check(PassageRules.isHurt(10, 40, 9, 20), "o teto caiu e apanhou sem encostar nele");
        check(!PassageRules.isHurt(20, 20, 20, 40), "vestiu a armadura");
        check(PassageRules.isHurt(20, 20, 19, 40), "vestiu a armadura e apanhou");
    }

    private static void body() {
        check(PassageRules.gone(0) == 0 && PassageRules.gone(PassageRules.DISSOLVES - 1) == 1, "some inteiro antes da passagem");
        check(PassageRules.back(0) == 0 && PassageRules.back(PassageRules.REBUILDS - 1) == 1, "volta inteiro");
        for (float age = 0; age < PassageRules.DISSOLVES; age += 0.5F) {
            check(PassageRules.gone(age + 0.5F) >= PassageRules.gone(age), "nunca volta atrás enquanto se desfaz");
            check(PassageRules.back(age + 0.5F) >= PassageRules.back(age), "nem enquanto se refaz");
            float then = PassageRules.gone(age);
            check(PassageRules.givenBack(then, 0) == then && PassageRules.givenBack(then, PassageRules.GIVES_BACK) == 0, "o círculo quebrado devolve o corpo inteiro");
        }
    }

    private static void check(boolean right, String what) {
        if (!right) throw new AssertionError(what);
        checks++;
    }
}
