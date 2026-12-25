package dev.minesla.leve;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Opções do mod. O arquivo fica em {@code config/minesla_leve-common.toml}; os campos abaixo são a cópia que o jogo lê
 * a cada quadro, porque consultar o arquivo de configuração em todo desenho custaria mais do que parte das melhorias.
 */
public final class Ajustes {
    public static final int FPS_SEM_LIMITE = 260;
    public static final int PARTICULAS_SEM_LIMITE = 16_384;

    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue OCULTAR_MOBS;
    private static final ModConfigSpec.BooleanValue OCULTAR_BLOCOS;
    private static final ModConfigSpec.BooleanValue FOLHAS_ECONOMICAS;
    private static final ModConfigSpec.BooleanValue LUZ_DE_PARTICULAS;
    private static final ModConfigSpec.IntValue MAXIMO_DE_PARTICULAS;
    private static final ModConfigSpec.IntValue FPS_SEM_FOCO;
    private static final ModConfigSpec.IntValue FPS_MINIMIZADO;
    private static final ModConfigSpec.EnumValue<Contador> CONTADOR;

    public enum Contador { DESLIGADO, FPS, FPS_E_MEMORIA }

    /** Não desenhar mobs e itens que estão atrás de paredes. */
    public static boolean ocultarMobs = true;
    /** Não desenhar baús, placas e afins que estão atrás de paredes. */
    public static boolean ocultarBlocos = true;
    /** Nos gráficos rápidos, não desenhar as faces entre uma folha e outra. */
    public static boolean folhasEconomicas = true;
    /** Consultar a luz de cada partícula uma vez por tick, e não uma vez por quadro. */
    public static boolean luzDeParticulas = true;
    public static int maximoDeParticulas = 4000;
    public static int fpsSemFoco = 30;
    public static int fpsMinimizado = 10;
    public static Contador contador = Contador.DESLIGADO;

    static {
        ModConfigSpec.Builder arquivo = new ModConfigSpec.Builder();
        OCULTAR_MOBS = arquivo.comment("Nao desenhar mobs e itens escondidos atras de paredes.").define("ocultarMobs", ocultarMobs);
        OCULTAR_BLOCOS = arquivo.comment("Nao desenhar baus, placas e afins escondidos atras de paredes.").define("ocultarBlocos", ocultarBlocos);
        FOLHAS_ECONOMICAS = arquivo.comment("Nos graficos rapidos, nao desenhar as faces entre uma folha e outra.").define("folhasEconomicas", folhasEconomicas);
        LUZ_DE_PARTICULAS = arquivo.comment("Consultar a luz de cada particula uma vez por tick.").define("luzDeParticulas", luzDeParticulas);
        MAXIMO_DE_PARTICULAS = arquivo.comment("Maximo de particulas ao mesmo tempo. 16384 desliga o limite.")
                .defineInRange("maximoDeParticulas", maximoDeParticulas, 250, PARTICULAS_SEM_LIMITE);
        FPS_SEM_FOCO = arquivo.comment("FPS maximo com outra janela na frente. 260 desliga o limite.").defineInRange("fpsSemFoco", fpsSemFoco, 5, FPS_SEM_LIMITE);
        FPS_MINIMIZADO = arquivo.comment("FPS maximo com o jogo minimizado. 260 desliga o limite.").defineInRange("fpsMinimizado", fpsMinimizado, 5, FPS_SEM_LIMITE);
        CONTADOR = arquivo.comment("Contador na tela.").defineEnum("contador", contador);
        SPEC = arquivo.build();
    }

    private Ajustes() {}

    static void ler() {
        ocultarMobs = OCULTAR_MOBS.get();
        ocultarBlocos = OCULTAR_BLOCOS.get();
        folhasEconomicas = FOLHAS_ECONOMICAS.get();
        luzDeParticulas = LUZ_DE_PARTICULAS.get();
        maximoDeParticulas = MAXIMO_DE_PARTICULAS.get();
        fpsSemFoco = FPS_SEM_FOCO.get();
        fpsMinimizado = FPS_MINIMIZADO.get();
        contador = CONTADOR.get();
    }

    /** Grava no arquivo o que está valendo agora. */
    public static void salvar() {
        OCULTAR_MOBS.set(ocultarMobs);
        OCULTAR_BLOCOS.set(ocultarBlocos);
        FOLHAS_ECONOMICAS.set(folhasEconomicas);
        LUZ_DE_PARTICULAS.set(luzDeParticulas);
        MAXIMO_DE_PARTICULAS.set(maximoDeParticulas);
        FPS_SEM_FOCO.set(fpsSemFoco);
        FPS_MINIMIZADO.set(fpsMinimizado);
        CONTADOR.set(contador);
        SPEC.save();
    }
}
