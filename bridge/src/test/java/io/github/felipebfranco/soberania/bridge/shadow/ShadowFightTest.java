package io.github.felipebfranco.soberania.bridge.shadow;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Whom the shadows fight, and who answers for whom, without the game. */
public final class ShadowFightTest {
    private static int checks;

    public static void main(String[] args) {
        foes();
        fullBook();
        friendsLeaveTheBook();
        bonds();
        circles();
        System.out.println("Briga das sombras: " + checks + " verificações, todas certas.");
    }

    private static void foes() {
        FoeBook<String> book = new FoeBook<>();
        UUID wolf = UUID.randomUUID();
        check(!book.has(wolf), "ninguém é inimigo antes da briga");
        check(book.mark(wolf, "lobo", 100), "o primeiro golpe é novidade");
        check(!book.mark(wolf, "lobo", 200), "o segundo não é");
        book.forget(200 + FoeBook.MEMORY, who -> false);
        check(book.has(wolf), "o segundo golpe renova o prazo");
        book.forget(201 + FoeBook.MEMORY, who -> false);
        check(!book.has(wolf), "depois do prazo é esquecido");
    }

    private static void fullBook() {
        FoeBook<Integer> book = new FoeBook<>();
        UUID first = UUID.randomUUID();
        book.mark(first, 0, 0);
        for (int i = 1; i < FoeBook.MOST; i++) check(book.mark(UUID.randomUUID(), i, 0), "cabe");
        UUID late = UUID.randomUUID();
        check(!book.mark(late, 99, 0) && !book.has(late), "cheio, não entra mais ninguém");
        book.mark(first, 0, 50);
        book.forget(FoeBook.MEMORY + 1, who -> false);
        check(book.size() == 1 && book.has(first), "quem já estava ainda se renova");
    }

    private static void friendsLeaveTheBook() {
        FoeBook<String> book = new FoeBook<>();
        UUID player = UUID.randomUUID(), zombie = UUID.randomUUID();
        book.mark(player, "jogador", 0);
        book.mark(zombie, "zumbi", 0);
        book.forget(1, "jogador"::equals);
        check(!book.has(player) && book.has(zombie), "quem entrou no time deixa de ser inimigo, e só ele");
        check(book.all().equals(List.of("zumbi")), "sobra o zumbi");
    }

    private static final Map<String, List<String>> ABOVE = Map.of("flecha", List.of("esqueleto"), "esqueleto", List.of("sombra"), "sombra", List.of("portador"),
        "lobo", List.of("amigo", "outro"), "presa", List.of("vex"), "vex", List.of("evocador"));

    private static List<String> above(String one) {
        return ABOVE.getOrDefault(one, List.of());
    }

    private static void bonds() {
        check(Bonds.reaches("flecha", ShadowFightTest::above, "portador"::equals), "a flecha do ajudante da sombra é do portador");
        check(Bonds.reaches("lobo", ShadowFightTest::above, "outro"::equals), "vale qualquer um dos dois donos");
        check(!Bonds.reaches("presa", ShadowFightTest::above, "portador"::equals), "a do evocador não é");
        check(!Bonds.reaches("portador", ShadowFightTest::above, "sombra"::equals), "o vínculo não desce");
        check(List.copyOf(Bonds.chain("presa", ShadowFightTest::above)).equals(List.of("presa", "vex", "evocador")), "do mais perto ao mais longe");
    }

    private static void circles() {
        Set<Integer> asked = new HashSet<>();
        check(!Bonds.reaches(1, one -> {
            asked.add(one);
            return List.of(one % 3 + 1);
        }, one -> one == 9), "um dono do outro não trava");
        check(asked.size() == 3, "cada um é visto uma vez");
        check(Bonds.chain(0, one -> List.of(one + 1)).size() == Bonds.DEPTH + 1, "uma fila sem fim acaba");
    }

    private static void check(boolean right, String why) {
        checks++;
        if (!right) throw new AssertionError(why);
    }
}
