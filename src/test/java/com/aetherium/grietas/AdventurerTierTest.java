package com.aetherium.grietas;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdventurerTierTest {
    @Test void parsesSssPlusAndLocalizedNames() {
        assertEquals(AdventurerTier.SSS_PLUS, AdventurerTier.fromId("SSS+"));
        assertEquals(AdventurerTier.LEGENDARY, AdventurerTier.fromId("Legendario"));
        assertEquals(AdventurerTier.MYTHIC, AdventurerTier.fromId("Mítico"));
    }
    @Test void comparesProgressionWithoutMixingOtherRanks() {
        assertTrue(AdventurerTier.MYTHIC.isAtLeast(AdventurerTier.SSS_PLUS));
        assertFalse(AdventurerTier.A.isAtLeast(AdventurerTier.S));
    }
    @Test void rejectsUnknownRank() {
        assertThrows(IllegalArgumentException.class, () -> AdventurerTier.fromId("DIVINO"));
    }
}