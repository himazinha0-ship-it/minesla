package dev.minesla.rpg;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Opções por mundo, em {@code <mundo>/serverconfig/minesla-server.toml}. */
public final class MineslaConfig {
    public static final ModConfigSpec.DoubleValue XP_MULTIPLIER;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        XP_MULTIPLIER = builder
                .comment("Multiplica todo o XP de RPG ganho com mobs e minerios. 0 desliga o ganho.")
                .defineInRange("multiplicadorDeXp", 1.0, 0.0, 100.0);
        SPEC = builder.build();
    }

    private MineslaConfig() {}
}
