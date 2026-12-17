package com.aetherium.grietas;

import java.util.Objects;

/**
 * Coordinates the Grietas lifecycle with an external temporary-portal provider
 * without adding a compile-time dependency on the portals plugin.
 */
public final class RiftPortalCoordinator {
    public interface PortalProvider {
        void openTemporary(String riftId, String originWorld, String riftWorld);
        void closeTemporary(String riftId);
    }

    private final RiftService rifts;
    private final PortalProvider portals;

    public RiftPortalCoordinator(RiftService rifts, PortalProvider portals) {
        this.rifts = Objects.requireNonNull(rifts);
        this.portals = Objects.requireNonNull(portals);
    }

    public RiftService.Rift open(String id, String originWorld, String riftWorld,
                                AdventurerTier minimumTier) {
        RiftService.Rift created = rifts.open(id, originWorld, riftWorld, minimumTier);
        try {
            portals.openTemporary(id, originWorld, riftWorld);
            return created;
        } catch (RuntimeException failure) {
            rifts.complete(id);
            throw new IllegalStateException("No se pudo crear el portal de la Grieta.", failure);
        }
    }

    public void complete(String id) {
        rifts.complete(id);
        portals.closeTemporary(id);
    }

    /** Rebuild temporary portal registrations for active expeditions after a plugin/server restart. */
    public void restoreActive() {
        for (RiftService.Rift rift : rifts.all()) {
            if (rift.state() == RiftService.State.OPEN && System.currentTimeMillis() < rift.closesAt()
                    && rift.originWorld() != null && !rift.originWorld().isBlank()) {
                portals.openTemporary(rift.id(), rift.originWorld(), rift.world());
            } else {
                portals.closeTemporary(rift.id());
            }
        }
    }

    /** Call from the existing low-frequency maintenance task for each known rift ID. */
    public void synchronizeExpiration(String id) {
        rifts.expire();
        RiftService.Rift current = rifts.find(id).orElse(null);
        if (current == null || current.state() != RiftService.State.OPEN) {
            portals.closeTemporary(id);
        }
    }
}
