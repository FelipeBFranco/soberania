package io.github.felipebfranco.soberania.bridge.npc.shop;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.mission.Feats;
import io.github.felipebfranco.soberania.bridge.network.ShopPayload;
import io.github.felipebfranco.soberania.bridge.npc.NpcTexts;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The counter of a stall, on the server: says what there is and does the trades. The client only draws and asks. */
public final class ShopCounter {
    private static final double MAX_DISTANCE_SQR = 64;
    private static final int MOST_LOTS = 999;

    private ShopCounter() {}

    /** The Tensura's coins, from the smallest. Looked up once the registries are full. */
    private static final class Coins {
        static final Item[] ITEMS = {coin("bronze_coin"), coin("silver_coin"), coin("gold_coin"), coin("stellar_gold_coin")};

        private static Item coin(String name) {
            return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("tensura", name));
        }
    }

    /** @param spilled whether something did not fit in the pockets and lies at the player's feet */
    private record Done(Prices.Deal deal, boolean spilled) {
        static final Done NOTHING = new Done(Prices.Deal.NONE, false);
    }

    public static Item coin(int kind) {
        return Coins.ITEMS[kind];
    }

    /** @param selling the side to open first: what the player sells, or what the player buys */
    public static boolean open(ServerPlayer player, SoberaniaNpc npc, boolean selling) {
        Shop shop = Shop.of(npc.npcId());
        if (shop == null || shop.sells().isEmpty() && shop.buys().isEmpty()) return false;
        show(player, npc, shop, shop.buys().isEmpty() ? false : shop.sells().isEmpty() || selling, ShopPayload.Note.NONE, 0, false);
        return true;
    }

    public static void trade(ServerPlayer player, int entityId, boolean selling, int index, int lots) {
        if (!(player.level().getEntity(entityId) instanceof SoberaniaNpc npc) || npc.distanceToSqr(player) > MAX_DISTANCE_SQR || !player.isAlive()) return;
        Shop shop = Shop.of(npc.npcId());
        if (shop == null || lots <= 0) return;
        List<Shop.Good> goods = selling ? shop.buys() : shop.sells();
        if (index < 0 || index >= goods.size()) return;
        Shop.Good good = goods.get(index);
        String stall = npc.npcId().toString();
        ShopLedger ledger = ShopLedger.of(player.server);
        ShopLedger.Account account = ledger.account(player.getUUID(), today(player));
        int wanted = Math.min(lots, MOST_LOTS);
        Done done = selling ? sell(player, shop, good, account, stall, wanted) : buy(player, good, account, stall, wanted);
        Prices.Deal deal = done.deal();
        ShopPayload.Note note;
        if (deal.lots() == 0) {
            note = selling ? whyNotSold(player, shop, good, account, stall) : account.bought(stall + "|" + good.key()) >= good.quota() ? ShopPayload.Note.SOLD_OUT : ShopPayload.Note.NO_MONEY;
        } else {
            note = selling ? ShopPayload.Note.SOLD : ShopPayload.Note.BOUGHT;
            ledger.setDirty();
            if (selling) Feats.sold(player, npc.npcId(), account.buyers());
            else Feats.bought(player, npc.npcId());
            player.level().playSound(null, npc.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7F, selling ? 1.3F : 1);
        }
        show(player, npc, shop, selling, note, deal.coins(), done.spilled());
    }

    private static Done buy(ServerPlayer player, Shop.Good good, ShopLedger.Account account, String stall, int lots) {
        String key = stall + "|" + good.key();
        int[] coins = coins(player);
        Prices.Deal deal = Prices.buy(good.price(), account.bought(key), good.quota(), lots, Prices.worth(coins));
        if (deal.lots() == 0) return Done.NOTHING;
        boolean spilled = settle(player, coins, Prices.pay(coins, deal.coins()));
        account.addBought(key, deal.lots());
        spilled |= give(player, good.stack(), deal.lots() * good.stack().getCount());
        return new Done(deal, spilled);
    }

    private static Done sell(ServerPlayer player, Shop shop, Shop.Good good, ShopLedger.Account account, String stall, int lots) {
        int owned = count(player, good.stack()) / good.stack().getCount();
        Prices.Deal deal = Prices.sell(good.price(), account.sold(good.key()), good.quota(), Math.min(lots, owned), purse(shop) - account.received(stall));
        if (deal.lots() == 0) return Done.NOTHING;
        take(player, good.stack(), deal.lots() * good.stack().getCount());
        account.addSold(good.key(), deal.lots(), stall, deal.coins());
        int[] pay = Prices.coins(deal.coins());
        boolean spilled = false;
        for (int i = 0; i < pay.length; i++) spilled |= give(player, new ItemStack(coin(i)), pay[i]);
        return new Done(deal, spilled);
    }

    private static ShopPayload.Note whyNotSold(ServerPlayer player, Shop shop, Shop.Good good, ShopLedger.Account account, String stall) {
        if (count(player, good.stack()) < good.stack().getCount()) return ShopPayload.Note.NOTHING_TO_SELL;
        int next = Prices.paid(good.price(), account.sold(good.key()), good.quota());
        return next == 0 ? ShopPayload.Note.ENOUGH : ShopPayload.Note.PURSE_EMPTY;
    }

    private static void show(ServerPlayer player, SoberaniaNpc npc, Shop shop, boolean selling, ShopPayload.Note note, int coins, boolean spilled) {
        String stall = npc.npcId().toString();
        ShopLedger.Account account = ShopLedger.of(player.server).account(player.getUUID(), today(player));
        List<ShopPayload.Line> sells = new ArrayList<>(), buys = new ArrayList<>();
        for (Shop.Good good : shop.sells()) {
            sells.add(new ShopPayload.Line(good.stack(), good.group(), good.price(), good.price(), Math.max(0, good.quota() - account.bought(stall + "|" + good.key())), 0));
        }
        for (Shop.Good good : shop.buys()) {
            int sold = account.sold(good.key()), room = Prices.room(sold, good.quota());
            buys.add(new ShopPayload.Line(good.stack(), good.group(), good.price(), Prices.paid(good.price(), sold, good.quota()), room, room == 0 ? 0 : good.quota() - sold % good.quota()));
        }
        int left = ShopLedger.DAY - (int) Math.floorMod(player.server.overworld().getDayTime(), (long) ShopLedger.DAY);
        PacketDistributor.sendToPlayer(player, new ShopPayload(npc.getId(), NpcTexts.name(npc.getName()), selling, sells, buys,
            new ShopPayload.Till(purse(shop), Math.max(0, purse(shop) - account.received(stall)), left), note, coins, spilled));
    }

    /** What the stall pays to each player in a day, as this server set it. */
    private static int purse(Shop shop) {
        return (int) Math.min(Integer.MAX_VALUE, (long) shop.purse() * BridgeConfig.SHOP_PURSE.get() / 100);
    }

    private static long today(ServerPlayer player) {
        return Math.floorDiv(player.server.overworld().getDayTime(), (long) ShopLedger.DAY);
    }

    // The player's pockets.

    private static int[] coins(ServerPlayer player) {
        int[] coins = new int[Coins.ITEMS.length];
        for (int i = 0; i < coins.length; i++) coins[i] = count(player, new ItemStack(coin(i)));
        return coins;
    }

    private static boolean settle(ServerPlayer player, int[] before, int @Nullable [] after) {
        if (after == null) throw new IllegalStateException("paid without money");
        boolean spilled = false;
        for (int i = 0; i < before.length; i++) {
            if (after[i] < before[i]) take(player, new ItemStack(coin(i)), before[i] - after[i]);
            else spilled |= give(player, new ItemStack(coin(i)), after[i] - before[i]);
        }
        return spilled;
    }

    /** Only what is exactly as it is traded: nothing worn, named, enchanted or filled. */
    private static int count(ServerPlayer player, ItemStack kind) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) if (ItemStack.isSameItemSameComponents(stack, kind)) count += stack.getCount();
        return count;
    }

    private static void take(ServerPlayer player, ItemStack kind, int count) {
        for (ItemStack stack : player.getInventory().items) {
            if (count <= 0) return;
            if (!ItemStack.isSameItemSameComponents(stack, kind)) continue;
            int used = Math.min(count, stack.getCount());
            stack.shrink(used);
            count -= used;
        }
    }

    /** What does not fit falls at the player's feet, and nobody else can pick it up. Returns whether something fell. */
    private static boolean give(ServerPlayer player, ItemStack kind, int count) {
        boolean spilled = false;
        while (count > 0) {
            int part = Math.min(count, kind.getMaxStackSize());
            count -= part;
            ItemStack rest = ItemHandlerHelper.insertItemStacked(new PlayerMainInvWrapper(player.getInventory()), kind.copyWithCount(part), false);
            if (rest.isEmpty()) continue;
            ItemEntity fallen = new ItemEntity(player.level(), player.getX(), player.getY() + 0.2, player.getZ(), rest, 0, 0, 0);
            fallen.setTarget(player.getUUID());
            fallen.setPickUpDelay(20);
            player.level().addFreshEntity(fallen);
            spilled = true;
        }
        return spilled;
    }
}
