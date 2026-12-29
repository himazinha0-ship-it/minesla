package dev.minesla.rpg.backpack;

import java.util.List;
import java.util.Locale;

/** O que um chip faz na mochila. Os números de cada nível ficam todos aqui. */
public enum ChipType {
    /** Mais pilhas em cada espaço. */
    STACK(0, ChipTier.values()),
    /** Mais espaços. */
    SLOTS(0, ChipTier.values()),
    /** Fornalha: um combustível, depois 12 entradas e 12 saídas, das quais o nível libera uma parte. */
    FURNACE(25, ChipTier.values()),
    /** Puxa itens do chão. */
    MAGNET(0, ChipTier.values()),
    /** Diz o que pegar, o que deixar e o que destruir. */
    FILTER(14, ChipTier.values()),
    /** Usa uma cura quando a vida cai. */
    POTION(3, ChipTier.values()),
    /** Leva o que é pego do chão direto para a mochila. */
    GRAB(0, ChipTier.BASIC, ChipTier.DIAMOND),
    /** Bancada que enxerga os baús por perto. */
    CRAFT(9, ChipTier.DIAMOND),
    EAT(3, ChipTier.BASIC),
    SORT(0, ChipTier.BASIC),
    REFILL(0, ChipTier.BASIC),
    SOUL(0, ChipTier.BASIC);

    /** O que todos os ímãs juntos alcançam, em blocos. */
    static final int MAX_REACH = 32;
    static final int FURNACE_LANES = 12;

    private final String id = name().toLowerCase(Locale.ROOT);
    private final int slots;
    private final List<ChipTier> tiers;

    ChipType(int slots, ChipTier... tiers) {
        this.slots = slots;
        this.tiers = List.of(tiers);
    }

    public String id() {
        return id;
    }

    public List<ChipTier> tiers() {
        return tiers;
    }

    /** O nome do item: o nível só aparece em quem tem mais de um. */
    public String item(ChipTier tier) {
        return tiers.size() == 1 ? id + "_chip" : tier.id() + "_" + id + "_chip";
    }

    /** Espaços próprios guardados na mochila, no maior nível. */
    int slots() {
        return slots;
    }

    /** Se abre uma aba ao lado da mochila. */
    public boolean hasTab() {
        return slots > 0;
    }

    /** Quantos dos espaços próprios este nível usa. Na fornalha, conta só as entradas. */
    public static int open(ChipType type, int level) {
        return switch (type) {
            case FURNACE -> level;
            case FILTER -> level + 2;
            default -> type.slots;
        };
    }

    static int extraSlots(int level) {
        return level == 1 ? 5 : 9 * (level - 1);
    }

    /** Quantas vezes mais rápido que uma fornalha comum. */
    static float furnaceSpeed(int level) {
        return 1 + level * 0.5F;
    }

    static int reach(int level) {
        return 3 + level;
    }

    static int potionSeconds(int level) {
        return 65 - 5 * level;
    }
}
