package dev.minesla.rpg.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Preferências de cada jogador, em {@code config/minesla-client.toml}. */
public final class ClientConfig {
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE;
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        CAMERA_SHAKE = builder
                .comment("Forca do tremor e da inclinacao da camera em combate. 0 desliga.")
                .defineInRange("tremorDaCamera", 1.0, 0.0, 2.0);
        SPEC = builder.build();
    }

    private ClientConfig() {}
}
