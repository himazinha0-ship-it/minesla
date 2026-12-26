package dev.minesla.rpg.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Preferências de cada jogador, em {@code config/minesla-client.toml}. */
public final class ClientConfig {
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE;
    public static final ModConfigSpec.BooleanValue FIRST_PERSON_SWINGS;
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        CAMERA_SHAKE = builder
                .comment("Forca do tremor e da inclinacao da camera em combate. 0 desliga.")
                .defineInRange("tremorDaCamera", 1.0, 0.0, 2.0);
        FIRST_PERSON_SWINGS = builder
                .comment("Mostra os bracos do proprio corpo nos golpes em primeira pessoa. Desligado, a mao balanca como no jogo original.")
                .define("golpesEmPrimeiraPessoa", true);
        SPEC = builder.build();
    }

    private ClientConfig() {}
}
