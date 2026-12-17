package com.aetherium.grietas;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RiftPortalAnchorTest {
    @Test void detectsOnlyInsideConfiguredHorizontalRadiusAndVerticalBand() {
        var anchor = new RiftPortalAnchorStore.Anchor("rift_alpha", "world", 10.5, 64.0, -4.5, 2.5);
        assertTrue(anchor.contains("world", 12.0, 64.0, -4.5));
        assertTrue(anchor.contains("WORLD", 10.5, 66.5, -4.5));
        assertFalse(anchor.contains("nether", 10.5, 64.0, -4.5));
        assertFalse(anchor.contains("world", 13.1, 64.0, -4.5));
        assertFalse(anchor.contains("world", 10.5, 67.0, -4.5));
    }

    @Test void acceptsOnlyFiniteRadiusFromOneToSixBlocks() {
        assertTrue(RiftPortalAnchorStore.isValidRadius(1.0));
        assertTrue(RiftPortalAnchorStore.isValidRadius(2.5));
        assertTrue(RiftPortalAnchorStore.isValidRadius(6.0));
        assertFalse(RiftPortalAnchorStore.isValidRadius(0.99));
        assertFalse(RiftPortalAnchorStore.isValidRadius(6.01));
        assertFalse(RiftPortalAnchorStore.isValidRadius(Double.NaN));
        assertFalse(RiftPortalAnchorStore.isValidRadius(Double.POSITIVE_INFINITY));
    }
}
