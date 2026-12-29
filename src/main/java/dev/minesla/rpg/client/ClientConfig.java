package dev.minesla.rpg.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Preferências de cada jogador, em {@code config/minesla-client.toml}. */
public final class ClientConfig {
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE;
    public static final ModConfigSpec.BooleanValue FIRST_PERSON_SWINGS;
    public static final ModConfigSpec.BooleanValue SINGLE_HEART_ROW;
    static final ModConfigSpec.BooleanValue HEALTH_NUMBERS;
    static final ModConfigSpec.BooleanValue DAMAGE_NUMBERS;
    public static final ModConfigSpec.BooleanValue PARTY_HEALTH;
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        CAMERA_SHAKE = builder
                .comment("Forca do tremor e da inclinacao da camera em combate. 0 desliga.")
                .defineInRange("tremorDaCamera", 1.0, 0.0, 2.0);
        FIRST_PERSON_SWINGS = builder
                .comment("Mostra os bracos do proprio corpo nos golpes em primeira pessoa. Desligado, a mao balanca como no jogo original.")
                .define("golpesEmPrimeiraPessoa", true);
        SINGLE_HEART_ROW = builder
                .comment("Mostra a vida em uma fileira so de coracoes, que muda de cor a cada 10. Desligado, as fileiras empilham como no jogo original.")
                .define("coracoesEmUmaFileira", true);
        HEALTH_NUMBERS = builder
                .comment("Mostra a vida dos mobs e bosses em numeros.")
                .define("vidaDosMobs", true);
        DAMAGE_NUMBERS = builder
                .comment("Mostra o dano de cada golpe saindo do alvo e a soma da sequencia no canto direito de cima.")
                .define("numerosDeDano", true);
        PARTY_HEALTH = builder
                .comment("Mostra a vida dos amigos do grupo no canto esquerdo.")
                .define("vidaDoGrupo", true);
        SPEC = builder.build();
    }

    private ClientConfig() {}
}
