package dev.minesla.rpg.finale;

/** O que o dragão pode estar fazendo: os dez golpes e três gestos que não ferem. Os ticks valem para o golpe e para a pose. */
public enum DragonMove {
    NONE(0, 0, 0, 0, 0, false, false),
    /** O pescoço se encolhe, mira e avança. Pode ser aparado. */
    BITE(46, 30, 9, 34, 1, true, false),
    /** Uma pata sobe e desce, e o chão racha na direção do alvo. Pode ser aparado de perto. */
    CLAW(44, 40, 0, 30, 1, true, false),
    /** Gira o corpo inteiro com a cauda rente ao chão. */
    TAIL(52, 120, 0, 34, 1, true, false),
    /** Um feixe do vazio que persegue o alvo e deixa o chão queimando. */
    BREATH(104, 200, 10, 90, 1, true, true),
    /** Três batidas de asas que empurram e soltam lâminas de vento escuro. */
    GUST(64, 160, 0, 70, 1, true, true),
    /** Sai da arena e a atravessa rente ao chão. */
    DIVE(110, 160, 0, 200, 2, false, true),
    /** Estrelas mortas caem perto de cada um. */
    METEORS(96, 180, 0, 200, 2, false, true),
    /** Fendas que puxam e ferem. */
    RIFTS(54, 220, 0, 90, 3, true, true),
    /** Crias do vazio saem do chão. */
    SHADOWS(48, 700, 0, 90, 2, true, false),
    /** Junta tudo o que há em volta e explode. Só o escudo de gelo salva. */
    COLLAPSE(170, 800, 0, 200, 4, true, false),
    ROAR(56, 0, 0, 0, 5, true, true),
    TAKEOFF(44, 0, 0, 0, 5, true, true),
    /** Cai do céu, atingido por um raio. */
    FALL(40, 0, 0, 0, 5, true, true);

    public final int length;
    final int cooldown;
    /** Distância até o alvo, contada do meio do corpo. */
    final double min;
    final double max;
    /** A partir de que etapa ele usa. 5 é nunca: são gestos que outra coisa provoca. */
    public final int stage;
    final boolean onGround;
    final boolean inAir;

    DragonMove(int length, int cooldown, double min, double max, int stage, boolean onGround, boolean inAir) {
        this.length = length;
        this.cooldown = cooldown;
        this.min = min;
        this.max = max;
        this.stage = stage;
        this.onGround = onGround;
        this.inAir = inAir;
    }

    public boolean isAttack() {
        return stage >= 1 && stage <= 4;
    }
}
