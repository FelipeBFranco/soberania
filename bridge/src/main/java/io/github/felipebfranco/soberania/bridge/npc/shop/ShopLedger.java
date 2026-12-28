package io.github.felipebfranco.soberania.bridge.npc.shop;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** What each player bought and sold today. The days are the world's: sleeping brings the next one. */
final class ShopLedger extends SavedData {
    private static final String FILE = "soberania_lojas";
    static final int DAY = 24000;

    /** The day it was last looked at; lots bought by stall and item; lots in the tank by item; coins received by stall. */
    static final class Account {
        private long day;
        private final Map<String, Integer> bought = new HashMap<>();
        private final Map<String, Integer> sold = new HashMap<>();
        private final Map<String, Integer> received = new HashMap<>();

        int bought(String key) {
            return bought.getOrDefault(key, 0);
        }

        int sold(String key) {
            return sold.getOrDefault(key, 0);
        }

        int received(String npc) {
            return received.getOrDefault(npc, 0);
        }

        /** How many stalls bought something from the player today. */
        int buyers() {
            return received.size();
        }

        void addBought(String key, int lots) {
            bought.merge(key, lots, Integer::sum);
        }

        void addSold(String key, int lots, String npc, int coins) {
            sold.merge(key, lots, Integer::sum);
            received.merge(npc, coins, Integer::sum);
        }

        /** The clock put back by a command counts as another day but forgives nothing sold. */
        private boolean turn(long today) {
            if (day == today) return false;
            long passed = today - day;
            day = today;
            bought.clear();
            received.clear();
            for (Iterator<Map.Entry<String, Integer>> entries = sold.entrySet().iterator(); entries.hasNext(); ) {
                Map.Entry<String, Integer> entry = entries.next();
                Integer quota = Shop.quota(entry.getKey());
                int left = quota == null ? 0 : Prices.drained(entry.getValue(), quota, passed);
                if (left == 0) entries.remove();
                else entry.setValue(left);
            }
            return true;
        }
    }

    private final Map<UUID, Account> accounts = new HashMap<>();

    static ShopLedger of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(ShopLedger::new, ShopLedger::load), FILE);
    }

    Account account(UUID player, long today) {
        Account account = accounts.computeIfAbsent(player, id -> new Account());
        if (account.turn(today)) setDirty();
        return account;
    }

    static ShopLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        ShopLedger ledger = new ShopLedger();
        for (String player : tag.getAllKeys()) {
            CompoundTag saved = tag.getCompound(player);
            Account account = new Account();
            account.day = saved.getLong("day");
            read(saved.getCompound("bought"), account.bought);
            read(saved.getCompound("sold"), account.sold);
            read(saved.getCompound("received"), account.received);
            ledger.accounts.put(UUID.fromString(player), account);
        }
        return ledger;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        accounts.forEach((player, account) -> {
            CompoundTag saved = new CompoundTag();
            saved.putLong("day", account.day);
            saved.put("bought", write(account.bought));
            saved.put("sold", write(account.sold));
            saved.put("received", write(account.received));
            tag.put(player.toString(), saved);
        });
        return tag;
    }

    private static void read(CompoundTag from, Map<String, Integer> to) {
        for (String key : from.getAllKeys()) to.put(key, from.getInt(key));
    }

    private static CompoundTag write(Map<String, Integer> from) {
        CompoundTag tag = new CompoundTag();
        from.forEach(tag::putInt);
        return tag;
    }
}
