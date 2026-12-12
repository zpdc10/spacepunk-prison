package dev.spacepunk.prison.trade;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TradeRecoveryTest {
    @Test void fullInventoryRetainsRemainderUntilCollected() {
        var state = new TradeStore.State();
        state.escrow.put("a", List.of("64 ore"));
        state.recover();
        assertEquals(0, state.claim("a", item -> item));
        assertEquals(1, state.claim("a", item -> "32 ore"));
        assertEquals(List.of("32 ore"), state.returns.get("a"));
        assertEquals(1, state.claim("a", item -> null));
        assertEquals(0, state.claim("a", item -> fail("already claimed")));
    }

    @Test void cancelledEscrowReturnsToEachOwnerOnlyOnce() {
        var state = new TradeStore.State();
        state.escrow.put("a", List.of("ore"));
        state.escrow.put("b", List.of("crystal"));
        state.recover();
        state.recover();
        assertTrue(state.escrow.isEmpty());
        assertEquals(List.of("ore"), state.returns.get("a"));
        assertEquals(List.of("crystal"), state.returns.get("b"));
    }
}
