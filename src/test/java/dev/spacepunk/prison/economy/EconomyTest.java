package dev.spacepunk.prison.economy;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EconomyTest {
    @Test void creditsSaturateInsteadOfWrapping() {
        assertEquals(Long.MAX_VALUE, EconomyManager.saturatedAdd(Long.MAX_VALUE - 10, 11));
        assertEquals(20, EconomyManager.saturatedAdd(10, 10));
    }
}
