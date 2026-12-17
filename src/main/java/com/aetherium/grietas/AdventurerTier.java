package com.aetherium.grietas;

/** Adventurer progression is separate from divine or civilization hierarchies. */
public enum AdventurerTier {
    F(0), E(1), D(2), C(3), B(4), A(5),
    S(6), SS(7), SSS(8), SSS_PLUS(9), LEGENDARY(10), MYTHIC(11);

    private final int order;
    AdventurerTier(int order) { this.order = order; }
    public int order() { return order; }

    public boolean isAtLeast(AdventurerTier required) {
        return this.order >= required.order;
    }

    public static AdventurerTier fromId(String id) {
        if (id == null) throw new IllegalArgumentException("Rango requerido.");
        return switch (id.trim().toUpperCase().replace("+", "_PLUS")) {
            case "F" -> F; case "E" -> E; case "D" -> D; case "C" -> C;
            case "B" -> B; case "A" -> A; case "S" -> S; case "SS" -> SS;
            case "SSS" -> SSS; case "SSS_PLUS" -> SSS_PLUS;
            case "LEGENDARIO", "LEGENDARY" -> LEGENDARY;
            case "MITICO", "MÍTICO", "MYTHIC" -> MYTHIC;
            default -> throw new IllegalArgumentException("Rango desconocido: " + id);
        };
    }
}
