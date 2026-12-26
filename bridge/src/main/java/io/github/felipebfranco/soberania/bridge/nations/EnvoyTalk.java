package io.github.felipebfranco.soberania.bridge.nations;

import com.minecolonies.api.colony.IColony;
import io.github.felipebfranco.soberania.bridge.nations.core.ColonyDiplomacy;
import io.github.felipebfranco.soberania.bridge.nations.core.Culture;
import io.github.felipebfranco.soberania.bridge.nations.core.Contract;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.Proposal;
import io.github.felipebfranco.soberania.bridge.nations.core.Relation;
import io.github.felipebfranco.soberania.bridge.nations.core.Route;
import io.github.felipebfranco.soberania.bridge.nations.core.Words;
import io.github.felipebfranco.soberania.bridge.npc.ItemNames;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue.Choice;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** What the envoys of other nations say: proposals first, then the business of the treaty. */
public final class EnvoyTalk {
    private static final Item SILVER = item("tensura:silver_coin");
    private static final Item BRONZE = item("tensura:bronze_coin");
    private static final Item GOLD = item("tensura:gold_coin");
    static final int BRONZE_PER_SILVER = 10;
    private static final int SILVER_PER_GOLD = 25;

    /** Everything a line of the talk needs. Looked up again at each answer, because a day may have passed. */
    private record Scene(ServerPlayer player, SoberaniaNpc npc, NationData data, Nation nation, Nation host, IColony colony) {
        void say(String text, Choice... choices) {
            NpcDialogue.showChoices(player, npc, text, List.of(choices));
        }
    }

    private interface Line {
        void run(Scene scene);
    }

    private EnvoyTalk() {}

    public static void open(ServerPlayer player, SoberaniaNpc npc) {
        with(player, npc, EnvoyTalk::start);
    }

    private static void with(ServerPlayer player, SoberaniaNpc npc, Line line) {
        NationData data = NationData.of(player.server);
        Nation nation = data.world.nations.get(npc.nation());
        Nation host = data.world.nations.get(npc.host());
        IColony colony = host == null ? null : Nations.colony(host);
        if (nation != null && npc.npcId().equals(Posts.KEEPER)) atPost(player, npc, data, nation);
        else if (nation == null || colony == null) NpcDialogue.showChoices(player, npc, "Estou só de passagem.", List.of());
        else line.run(new Scene(player, npc, data, nation, host, colony));
    }

    private static Choice choice(String text, Line line) {
        return new Choice(text, (player, npc) -> with(player, npc, line));
    }

    private static final Choice BYE = Choice.close("Até logo.");

    private static void start(Scene s) {
        if (!Nations.governs(s.player, s.colony)) {
            s.say("Trago palavras " + Words.of(s.nation.ruler) + " para quem governa " + s.host.name + ". Você não é essa pessoa, é?",
                choice("O que se passa no mundo?", EnvoyTalk::world), BYE);
            return;
        }
        Proposal proposal = s.data.diplomacy.proposals.get(s.host.id);
        if (proposal != null && proposal.nation() == s.nation.id) propose(s, proposal);
        else if (ColonyDiplomacy.hasTreaty(relation(s))) business(s);
        else s.say("Minha missão aqui acabou. Boa sorte com a sua terra.");
    }

    // Proposals.

    private static void propose(Scene s, Proposal proposal) {
        String greeting = (Governments.isOwner(s.player, s.colony) && !s.host.title.isEmpty() ? Governments.ruler(s.host, s.colony) + ", venho" : "Venho")
            + " em nome " + Words.of(s.nation.ruler) + ", " + Words.of(s.nation.house) + ", que governa " + s.nation.name + ". ";
        String coins = coins(proposal.amount());
        String text = switch (proposal.kind()) {
            case TRADE -> greeting + "Vimos fumaça de chaminé onde antes só havia mato. Propomos um tratado de comércio: suas cargas chegam a nós, e as nossas a vocês.";
            case ALLIANCE -> greeting + "Vocês cumpriram a palavra até aqui, e isso anda raro. Queremos fazer do tratado uma aliança. Os nossos inimigos não vão gostar.";
            case TRIBUTE -> greeting + "As estradas daqui são seguras porque nós deixamos. Segurança tem preço: " + coins + ".";
            case PEACE -> greeting + "Isto já custou gente demais dos dois lados. Paguem " + coins + " pelos nossos mortos e teremos trinta dias de paz.";
            case ULTIMATUM -> greeting + "Não vim conversar. " + coins(proposal.amount()) + " em " + days(Math.max(1, Proposal.PATIENCE - (s.data.world.day - proposal.day())))
                + ", ou o exército vem buscar. Há um terceiro caminho: jurar lealdade " + Words.to(s.nation.ruler) + ".";
        };
        boolean paid = proposal.amount() > 0;
        List<Choice> choices = new ArrayList<>();
        choices.add(choice(paid ? "Aqui estão as " + coins + "." : "Eu aceito.", now -> answer(now, proposal, true)));
        if (proposal.kind() == Proposal.Kind.ULTIMATUM) {
            if (!proposal.haggled()) choices.add(choice("É muito. Pense de novo no preço.", now -> haggle(now, proposal)));
            choices.add(choice("Juramos lealdade.", now -> now.say("Um tributo pequeno, toda semana. Em troca, comércio e a nossa proteção. Quem quebra o juramento vira inimigo.",
                choice("Eu juro.", then -> swear(then, proposal)), choice("Ainda não.", EnvoyTalk::start))));
        }
        choices.add(choice(switch (proposal.kind()) {
            case TRIBUTE -> "Não pago nada.";
            case ULTIMATUM -> "Venham buscar.";
            default -> "Não, obrigado.";
        }, now -> answer(now, proposal, false)));
        // An offer of alliance must not stand between the player and goods already on the road.
        if (ColonyDiplomacy.hasTreaty(relation(s))) choices.add(choice("Antes, os nossos negócios.", EnvoyTalk::business));
        choices.add(Choice.close("Preciso pensar."));
        s.say(text, choices.toArray(Choice[]::new));
    }

    private static void answer(Scene s, Proposal proposal, boolean accepted) {
        if (!isStanding(s, proposal)) return;
        if (accepted && proposal.amount() > 0) {
            int bronze = proposal.amount() * BRONZE_PER_SILVER;
            if (!payBronze(s.player, bronze)) {
                s.say("Eu conto as moedas duas vezes, sempre. Faltam. São " + proposal.amount() + " pratas, ou o mesmo valor em bronze ou ouro.", choice("Entendo.", EnvoyTalk::start));
                return;
            }
        }
        s.say(s.data.diplomacy.answer(proposal, accepted));
        s.data.setDirty();
    }

    private static void haggle(Scene s, Proposal proposal) {
        if (!isStanding(s, proposal)) return;
        Proposal less = s.data.diplomacy.haggle(proposal);
        s.data.setDirty();
        s.say(less == null ? "O preço é esse. Lá fora ninguém espera por vocês, e aqui dentro ninguém os ajuda."
            : "Temos pressa em outro lugar. " + coins(less.amount()) + ". Não vou perguntar de novo a " + s.nation.ruler + ".", choice("Entendo.", EnvoyTalk::start));
    }

    private static void swear(Scene s, Proposal proposal) {
        if (!isStanding(s, proposal)) return;
        s.say(s.data.diplomacy.swear(proposal));
        s.data.setDirty();
    }

    /** Whether the offer the player is answering is still the one on the table. */
    private static boolean isStanding(Scene s, Proposal proposal) {
        if (proposal.equals(s.data.diplomacy.proposals.get(s.host.id)) && Nations.governs(s.player, s.colony)) return true;
        start(s);
        return false;
    }

    private static String coins(int silver) {
        return silver + (silver == 1 ? " moeda de prata" : " moedas de prata");
    }

    // The treaty's business.

    private static void business(Scene s) {
        List<Choice> choices = new ArrayList<>();
        List<Route> ready = s.data.diplomacy.delivered(s.host, s.nation);
        if (!ready.isEmpty()) choices.add(choice("Receber o que chegou (" + ready.size() + ")", EnvoyTalk::collect));
        choices.add(choice("Mandar uma carga", EnvoyTalk::offerSale));
        choices.add(choice("Encomendar mercadoria", EnvoyTalk::offerPurchase));
        choices.add(choice("Há trabalho para mim?", EnvoyTalk::work));
        choices.add(choice("Como estamos, " + s.nation.name + " e nós?", EnvoyTalk::standing));
        choices.add(choice("O que se passa no mundo?", EnvoyTalk::world));
        choices.add(choice("Quero encerrar o tratado.", now -> now.say("Assim, sem mais? " + now.nation.ruler + " vai perguntar o motivo.",
            choice("Está decidido.", EnvoyTalk::endTreaty), choice("Não, esqueça.", EnvoyTalk::start))));
        choices.add(BYE);
        s.say(ready.isEmpty() ? "Bem-vindo. Em que " + s.nation.name + " pode ajudar?" : "Boa hora. Tenho coisa sua aqui.", choices.toArray(Choice[]::new));
    }

    private static void offerSale(Scene s) {
        String item = s.nation.needs;
        if (s.data.diplomacy.isBusy(s.host, s.nation, true)) {
            s.say("A sua última carga ainda está na estrada" + eta(s, true) + ". Uma de cada vez.", choice("Está bem.", EnvoyTalk::start));
            return;
        }
        int price = s.data.diplomacy.price(s.nation, item, true);
        int days = s.data.diplomacy.travelDays(s.host, s.nation);
        s.say("Lá em casa está faltando " + name(item) + ". Pago " + coins(s.nation, price) + " por " + ColonyDiplomacy.LOAD + ". A viagem leva "
                + days(days) + ", e o pagamento espera aqui comigo.",
            choice("Pode levar.", now -> sell(now, item)), choice("Hoje não.", EnvoyTalk::start));
    }

    private static void sell(Scene s, String item) {
        if (!item.equals(s.nation.needs) || s.data.diplomacy.isBusy(s.host, s.nation, true) || !ColonyDiplomacy.hasTreaty(relation(s))) {
            start(s);
            return;
        }
        Item goods = item(item);
        if (!take(s.player, stack -> stack.is(goods), ColonyDiplomacy.LOAD)) {
            s.say("Preciso de " + ColonyDiplomacy.LOAD + " de " + name(item) + " na sua mochila. Não carrego promessa.", choice("Volto já.", EnvoyTalk::start));
            return;
        }
        s.data.diplomacy.send(s.host, s.nation, true);
        s.data.setDirty();
        s.say("Carga conferida. Sai ao amanhecer.", choice("Boa viagem.", EnvoyTalk::start));
    }

    private static void offerPurchase(Scene s) {
        String item = s.nation.makes;
        if (s.data.diplomacy.isBusy(s.host, s.nation, false)) {
            s.say("A sua última encomenda ainda está na estrada" + eta(s, false) + ". Uma de cada vez.", choice("Está bem.", EnvoyTalk::start));
            return;
        }
        int price = s.data.diplomacy.price(s.nation, item, false);
        s.say("Ninguém faz " + name(item) + " como nós. " + ColonyDiplomacy.LOAD + " por " + coins(s.nation, price) + ", pagos agora. Chega em "
                + days(s.data.diplomacy.travelDays(s.host, s.nation) + 1) + ".",
            choice("Fechado.", now -> buy(now, item, price)), choice("Hoje não.", EnvoyTalk::start));
    }

    private static void buy(Scene s, String item, int price) {
        if (!item.equals(s.nation.makes) || price != s.data.diplomacy.price(s.nation, item, false)
            || s.data.diplomacy.isBusy(s.host, s.nation, false) || !ColonyDiplomacy.hasTreaty(relation(s))) {
            offerPurchase(s);
            return;
        }
        int nation = s.nation.id;
        if (!take(s.player, stack -> NationCoin.is(stack, nation), price)) {
            s.say("Só aceito " + s.nation.coins + ", a nossa moeda. Mande uma carga primeiro e você terá algumas.", choice("Entendo.", EnvoyTalk::start));
            return;
        }
        s.data.diplomacy.send(s.host, s.nation, false);
        s.data.setDirty();
        s.say("Pedido anotado. O mensageiro sai ao amanhecer.", choice("Obrigado.", EnvoyTalk::start));
    }

    private static void collect(Scene s) {
        List<Route> ready = s.data.diplomacy.delivered(s.host, s.nation);
        boolean robbed = false;
        for (Route route : ready) {
            // Paid first, handed over next: a route can never be collected twice.
            route.state = Route.State.PAID;
            robbed |= route.lost > 0;
            int left = route.payout();
            ItemStack sample = route.selling ? NationCoin.of(s.nation, 1) : new ItemStack(item(route.item));
            while (left > 0) {
                int count = Math.min(left, sample.getMaxStackSize());
                ItemHandlerHelper.giveItemToPlayer(s.player, sample.copyWithCount(count));
                left -= count;
            }
        }
        s.data.setDirty();
        s.say(robbed ? "Bandidos pegaram a caravana no caminho. Salvamos metade. Sinto muito." : "Conferido e entregue. É bom fazer negócio com quem cumpre.",
            choice("Certo.", EnvoyTalk::start));
    }

    // Jobs.

    private static void work(Scene s) {
        work(s.player, s.npc, s.data, s.nation, s.host, new Choice("Voltar.", (player, npc) -> with(player, npc, EnvoyTalk::start)));
    }

    private static void work(ServerPlayer player, SoberaniaNpc npc, NationData data, Nation nation, @Nullable Nation home, Choice back) {
        Contract running = Contracts.of(data, player);
        if (running != null && running.nation == nation.id && running.isDone()) {
            Contracts.settle(data, player, nation, home);
            NpcDialogue.showChoices(player, npc, "Já me contaram. As estradas estão mais quietas. " + coins(nation, running.coins) + ", como combinado.", List.of(back));
        } else if (running != null) {
            Nation other = data.world.nations.get(running.nation);
            NpcDialogue.showChoices(player, npc, "Você já tem trabalho" + (other == nation ? " conosco" : " com " + other.name) + ": " + Contracts.describe(running)
                + ". Fez " + running.done + ", e o prazo é de " + days(Math.max(1, running.until - data.world.day)) + ".", List.of(back));
        } else {
            Contract offer = Contract.today(data.world, nation);
            NpcDialogue.showChoices(player, npc, "As estradas de " + nation.name + " andam perigosas. Pagamos " + coins(nation, offer.coins) + " por " + Contracts.describe(offer)
                    + ", em qualquer lugar do mundo. O prazo é de " + days(Contract.DAYS) + ". Quem caçar perto de você ajuda.",
                List.of(new Choice("Aceito.", (p, n) -> {
                    if (Contracts.of(data, p) == null) Contracts.accept(data, p, offer);
                    NpcDialogue.showChoices(p, n, "Boa caçada. Volte aqui, ou fale com qualquer pessoa nossa.", List.of(BYE));
                }), back));
        }
    }

    // The border post.

    /** The keeper deals with anyone, but buys loads only from who governs a colony with a treaty: carried in person, they pay better. */
    private static void atPost(ServerPlayer player, SoberaniaNpc npc, NationData data, Nation nation) {
        Nation home = homeOf(player, data, nation);
        Relation relation = home == null ? null : data.world.between(home, nation);
        if (relation != null && (relation.opinion() <= -30 || relation.state == Relation.State.WAR)) {
            NpcDialogue.showChoices(player, npc, "Você tem coragem de aparecer aqui, sendo de " + home.name + ". Dê meia-volta.", List.of());
            return;
        }
        Choice back = new Choice("Voltar.", EnvoyTalk::open);
        List<Choice> choices = new ArrayList<>();
        if (relation != null && ColonyDiplomacy.hasTreaty(relation)) {
            int price = carriedPrice(data, nation);
            choices.add(new Choice("Trouxe uma carga: " + ColonyDiplomacy.LOAD + " de " + name(nation.needs) + ", por " + coins(nation, price), (p, n) -> carry(p, n, nation.id, nation.needs, price)));
            int cost = data.diplomacy.price(nation, nation.makes, false);
            choices.add(new Choice("Levar " + ColonyDiplomacy.LOAD + " de " + name(nation.makes) + ", por " + coins(nation, cost), (p, n) -> pickUp(p, n, nation.id, nation.makes, cost)));
        }
        choices.add(new Choice("Há trabalho para mim?", (p, n) -> work(p, n, data, nation, home, back)));
        choices.add(new Choice("Que terra é esta?", (p, n) -> NpcDialogue.showChoices(p, n, "É " + land(nation) + ". Quem governa é "
            + nation.ruler + ", " + Words.of(nation.house) + ". Aqui se faz " + name(nation.makes) + ", e falta " + name(nation.needs) + ".", List.of(back))));
        choices.add(BYE);
        NpcDialogue.showChoices(player, npc, home == null ? "Viajante? O fogo é de todos. Negócio de carga é só com quem governa uma terra com tratado."
            : relation != null && ColonyDiplomacy.hasTreaty(relation) ? "Gente de " + home.name + "! Sente. A estrada cansa." : "De " + home.name + ", não é? Ainda não temos tratado, mas o fogo é de todos.", choices);
    }

    /** The colony the player speaks for before this nation. An officer of several speaks for the one it likes best. */
    private static @Nullable Nation homeOf(ServerPlayer player, NationData data, Nation before) {
        return data.world.nations.values().stream().filter(nation -> {
            IColony colony = nation.isPlayer() ? Nations.colony(nation) : null;
            return colony != null && Nations.governs(player, colony);
        }).max(Comparator.comparing((Nation nation) -> ColonyDiplomacy.hasTreaty(data.world.between(nation, before)))
            .thenComparing(nation -> data.world.between(nation, before).opinion())).orElse(null);
    }

    /** No caravan to pay and no bandits: a quarter more. */
    private static int carriedPrice(NationData data, Nation nation) {
        return (int) Math.ceil(data.diplomacy.price(nation, nation.needs, true) * 1.25);
    }

    private static void carry(ServerPlayer player, SoberaniaNpc npc, int nationId, String item, int price) {
        NationData data = NationData.of(player.server);
        Nation nation = data.world.nations.get(nationId);
        Nation home = homeOf(player, data, nation);
        if (nation == null || home == null || !item.equals(nation.needs) || price != carriedPrice(data, nation)) {
            open(player, npc);
            return;
        }
        Item goods = item(item);
        if (!take(player, stack -> stack.is(goods), ColonyDiplomacy.LOAD)) {
            NpcDialogue.showChoices(player, npc, "Conte de novo. Preciso de " + ColonyDiplomacy.LOAD + " de " + name(item) + ".", List.of(BYE));
            return;
        }
        for (int left = price; left > 0; left -= 64) ItemHandlerHelper.giveItemToPlayer(player, NationCoin.of(nation, Math.min(left, 64)));
        data.world.between(home, nation).remember("trouxe a carga em pessoa", 8, data.world.day + 20);
        data.world.changeNeeds(nation, new java.util.Random());
        data.setDirty();
        NpcDialogue.showChoices(player, npc, "Veio até aqui com isso nas costas? Vou contar a " + nation.ruler + ".", List.of(BYE));
    }

    private static void pickUp(ServerPlayer player, SoberaniaNpc npc, int nationId, String item, int cost) {
        NationData data = NationData.of(player.server);
        Nation nation = data.world.nations.get(nationId);
        if (nation == null || !item.equals(nation.makes) || cost != data.diplomacy.price(nation, item, false)) {
            open(player, npc);
            return;
        }
        if (!take(player, stack -> NationCoin.is(stack, nationId), cost)) {
            NpcDialogue.showChoices(player, npc, "Só aceito " + nation.coins + ", a nossa moeda.", List.of(BYE));
            return;
        }
        ItemStack goods = new ItemStack(item(item));
        for (int left = ColonyDiplomacy.LOAD; left > 0; left -= goods.getMaxStackSize()) {
            ItemHandlerHelper.giveItemToPlayer(player, goods.copyWithCount(Math.min(left, goods.getMaxStackSize())));
        }
        NpcDialogue.showChoices(player, npc, "Bem embalado. Cuidado com a ponte.", List.of(BYE));
    }

    private static void standing(Scene s) {
        Relation relation = relation(s);
        StringBuilder text = new StringBuilder(switch (relation.state) {
            case ALLIANCE -> "Somos aliados. ";
            case VASSALAGE -> "Vocês juraram lealdade, e nós juramos proteção. ";
            default -> "Temos um tratado de comércio. ";
        });
        int opinion = relation.opinion();
        text.append(opinion >= 40 ? "Lá se fala bem de vocês." : opinion >= 10 ? "Vocês são bem-vistos." : opinion > -10 ? "Ninguém tem queixa." : "Há resmungos na corte.");
        relation.memories.stream().sorted(Comparator.comparingInt((Relation.Memory m) -> Math.abs(m.value())).reversed()).limit(4)
            .forEach(m -> text.append("\n").append(m.value() >= 0 ? "§2+ " : "§4– ").append(m.reason()).append("§r"));
        s.say(text.toString(), choice("Entendo.", EnvoyTalk::start));
    }

    private static void endTreaty(Scene s) {
        s.data.diplomacy.endTreaty(s.host, s.nation);
        s.data.setDirty();
        s.say("Levarei a notícia. Não vai ser uma viagem alegre.");
    }

    private static void world(Scene s) {
        NpcDialogue.close(s.player);
        WorldView.show(s.player);
    }

    // The money changer of the capital.

    /** Trades foreign coins for the capital's, at today's value. */
    public static void exchange(ServerPlayer player, SoberaniaNpc npc) {
        NationData data = NationData.of(player.server);
        List<Choice> choices = new ArrayList<>();
        for (Nation nation : data.world.nations.values()) {
            int count = count(player, stack -> NationCoin.is(stack, nation.id));
            int worth = (int) Math.floor(count * nation.coinValue());
            if (count == 0) continue;
            choices.add(new Choice(coins(nation, count) + " por " + price(worth), (p, n) -> {
                // Counted again: the pockets may have changed since the window opened.
                if (take(p, stack -> NationCoin.is(stack, nation.id), count)) giveBronze(p, worth);
                exchange(p, n);
            }));
        }
        boolean none = choices.isEmpty();
        choices.add(BYE);
        NpcDialogue.showChoices(player, npc, none ? "Moeda de fora? Traga, que eu peso. O valor muda conforme a sorte de quem cunhou."
            : "Hoje pago isto. Amanhã, só o mundo sabe.", choices);
    }

    private static String land(Nation nation) {
        Culture culture = NationRules.culture(nation.culture);
        return culture == null ? nation.name : (culture.formal().isEmpty() ? nation.name : culture.formal()) + ", terra do " + culture.people();
    }

    // Goods and coins.

    private static Relation relation(Scene s) {
        return s.data.world.between(s.host, s.nation);
    }

    static Item item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? Items.AIR : BuiltInRegistries.ITEM.get(key);
    }

    static String name(String id) {
        return ItemNames.mark(item(id));
    }

    static String coins(Nation nation, int count) {
        return count + " " + (count == 1 ? nation.coin : nation.coins);
    }

    private static String days(int count) {
        return count == 1 ? "um dia" : count + " dias";
    }

    private static String eta(Scene s, boolean selling) {
        return s.data.diplomacy.routes.stream().filter(r -> r.colony == s.host.id && r.nation == s.nation.id && r.selling == selling)
            .findFirst().map(r -> switch (r.state) {
                case RESERVED -> ", esperando o amanhecer";
                case TRAVELLING -> ", a " + days(Math.max(1, r.arrives - s.data.world.day)) + " de chegar";
                default -> "";
            }).orElse("");
    }

    private static String price(int bronze) {
        int silver = bronze / BRONZE_PER_SILVER;
        int rest = bronze % BRONZE_PER_SILVER;
        String text = silver > 0 ? silver + (silver == 1 ? " prata" : " pratas") : "";
        return text + (rest > 0 || silver == 0 ? (silver > 0 ? " e " : "") + rest + (rest == 1 ? " bronze" : " bronzes") : "");
    }

    private static int count(ServerPlayer player, Predicate<ItemStack> which) {
        return player.getInventory().items.stream().filter(which).mapToInt(ItemStack::getCount).sum();
    }

    /** All or nothing. */
    private static boolean take(ServerPlayer player, Predicate<ItemStack> which, int amount) {
        if (count(player, which) < amount) return false;
        int left = amount;
        for (ItemStack stack : player.getInventory().items) {
            if (left <= 0) break;
            if (!which.test(stack)) continue;
            int used = Math.min(left, stack.getCount());
            stack.shrink(used);
            left -= used;
        }
        return true;
    }

    /** Pays with whatever mix of bronze, silver and gold the player has, and gives the change. */
    static boolean payBronze(ServerPlayer player, int amount) {
        int silverValue = BRONZE_PER_SILVER;
        int goldValue = BRONZE_PER_SILVER * SILVER_PER_GOLD;
        int bronze = count(player, stack -> stack.is(BRONZE));
        int silver = count(player, stack -> stack.is(SILVER));
        int gold = count(player, stack -> stack.is(GOLD));
        if (bronze + silver * silverValue + gold * goldValue < amount) return false;
        int useSilver = Math.min(silver, amount / silverValue);
        int left = amount - useSilver * silverValue;
        int useBronze = Math.min(bronze, left);
        left -= useBronze;
        if (left > 0 && useSilver < silver) {
            useSilver++;
            left -= silverValue;
        }
        int useGold = left > 0 ? (left + goldValue - 1) / goldValue : 0;
        left -= useGold * goldValue;
        int silvers = useSilver;
        int bronzes = useBronze;
        take(player, stack -> stack.is(SILVER), silvers);
        take(player, stack -> stack.is(BRONZE), bronzes);
        take(player, stack -> stack.is(GOLD), useGold);
        if (left < 0) giveBronze(player, -left);
        return true;
    }

    static void giveBronze(ServerPlayer player, int bronze) {
        give(player, SILVER, bronze / BRONZE_PER_SILVER);
        give(player, BRONZE, bronze % BRONZE_PER_SILVER);
    }

    private static void give(ServerPlayer player, @Nullable Item item, int count) {
        while (count > 0 && item != null && item != Items.AIR) {
            ItemStack stack = new ItemStack(item, Math.min(count, item.getDefaultMaxStackSize()));
            count -= stack.getCount();
            ItemHandlerHelper.giveItemToPlayer(player, stack);
        }
    }
}
