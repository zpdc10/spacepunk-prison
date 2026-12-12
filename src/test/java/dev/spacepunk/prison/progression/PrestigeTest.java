package dev.spacepunk.prison.progression;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.data.PlayerProfile;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PrestigeTest {
    @Test void resetsRunButKeepsTokensAndUpgrades() {
        UUID id = UUID.randomUUID();
        PlayerProfile p = new PlayerProfile(id, "Miner");
        p.balance(Currency.CREDITS, 300);
        p.balance(Currency.TOKENS, 12);
        p.balance(Currency.SHARDS, 3);
        var cargo = new CargoStore(null, Logger.getAnonymousLogger());
        cargo.load(p);
        var d = cargo.get(id);
        d.level = 4;
        d.runEarnings = 90;
        cargo.add(id, d, "ore", 10, 50);
        EconomyService economy = new EconomyService() {
            public long balance(UUID u, Currency c) { return p.balance(c); }
            public long give(UUID u, Currency c, long n, String reason) { p.balance(c, p.balance(c) + n); return p.balance(c); }
            public boolean take(UUID u, Currency c, long n, String reason) { p.balance(c, p.balance(c) - n); return true; }
            public void set(UUID u, Currency c, long n) { fail(); }
            public String format(Currency c, long n) { throw new UnsupportedOperationException(); }
        };
        ProgressionManager.settlePrestige(id, economy, cargo, 2);
        assertEquals(0, p.balance(Currency.CREDITS));
        assertEquals(12, p.balance(Currency.TOKENS));
        assertEquals(5, p.balance(Currency.SHARDS));
        assertEquals(4, d.level);
        assertEquals(0, d.runEarnings);
        assertTrue(d.items.isEmpty());
    }
}
