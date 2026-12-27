package io.github.felipebfranco.soberania.bridge.tiers;

/** The gauge without the game: it fills with the fight, opens once, lasts what it should and cools down alone. */
public final class SurgeMeterTest {
    private static int checks;

    public static void main(String[] args) {
        SurgeMeter meter = new SurgeMeter(0, 0);
        int blows = 1;
        while (!meter.gain(6, 240)) blows++;
        check(blows == 17 && meter.charge() == SurgeMeter.FULL, "dezessete golpes enchem, sem passar de cheio");
        meter.open(200);
        check(meter.charge() == 0 && !meter.gain(50, 240) && meter.charge() == 0, "no estado especial nada entra");
        int ticks = 1;
        while (!meter.tick()) ticks++;
        check(ticks == 200 && meter.surge() == 0, "dura o que foi pedido e avisa uma vez");
        check(!meter.tick(), "não termina de novo");
        meter.gain(40, 100);
        for (int i = 0; i < 100; i++) meter.tick();
        check(meter.charge() == 40, "espera antes de esfriar");
        for (int i = 0; i < 79; i++) meter.tick();
        check(meter.charge() > 0, "esfria aos poucos");
        for (int i = 0; i < 5; i++) meter.tick();
        check(meter.charge() == 0, "e para no zero");
        check(!meter.gain(0, 100) && !meter.gain(-5, 100) && meter.charge() == 0, "ganho nulo não enche");
        SurgeMeter read = new SurgeMeter(1000, -4);
        check(read.charge() == SurgeMeter.FULL && read.surge() == 0, "o que vem do disco fica dentro dos limites");
        read.empty();
        check(read.charge() == 0 && read.surge() == 0, "esvazia");
        System.out.println("Medidor dos metais: " + checks + " verificações, todas certas.");
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
