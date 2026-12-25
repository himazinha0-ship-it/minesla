package dev.minesla.rpg.gear;

/** Foco de um conjunto: físico (Núcleo de Guerra) ou mágico (Núcleo Arcano). */
public enum GearFocus {
    WAR("war"), ARCANE("arcane");

    private final String id;

    GearFocus(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
