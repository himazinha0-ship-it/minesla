package dev.minesla.rpg.fishing;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Random;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * O minigame da pesca, sem nada de tela nem de rede. Tudo sai da semente e de quando o botão foi apertado, então o cliente joga sem
 * atraso e o servidor refaz a mesma partida depois, para conferir. As posições vão de 0 (esquerda) a 1 (direita).
 */
public final class FishingGame {
    /**
     * @param bar largura da barra do jogador
     * @param speed quanto o peixe anda por tick, no máximo
     * @param patience ticks, em média, até o peixe mudar de ideia
     * @param gain quanto a captura enche por tick com o peixe dentro da barra
     * @param loss quanto esvazia com ele fora
     */
    public record Rules(float bar, float speed, int patience, float gain, float loss) {
        public static final StreamCodec<ByteBuf, Rules> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Rules::bar,
                ByteBufCodecs.FLOAT, Rules::speed, ByteBufCodecs.VAR_INT, Rules::patience, ByteBufCodecs.FLOAT, Rules::gain,
                ByteBufCodecs.FLOAT, Rules::loss, Rules::new);

        Rules wider(float times) {
            return new Rules(bar * times, speed, patience, gain, loss);
        }
    }

    public enum State { PLAYING, WON, LOST }

    /** Depois disto a linha arrebenta. */
    public static final int MAX_TICKS = 20 * 60;
    /** No começo a captura não esvazia, para dar tempo de achar o peixe. */
    private static final int GRACE = 30;
    private static final float START = 0.35F;
    private static final float PUSH = 0.0042F;
    private static final float DRAG = 0.92F;
    private static final float BOUNCE = -0.35F;

    private final Rules rules;
    private final Random random;
    private int tick;
    private float bar;
    private float barSpeed;
    private float fish = 0.5F;
    private float goal = 0.5F;
    private int rest = 12;
    private float progress = START;
    private boolean perfect = true;
    private State state = State.PLAYING;

    public FishingGame(long seed, Rules rules) {
        this.rules = rules;
        random = new Random(seed);
        bar = 0.5F - rules.bar / 2;
    }

    /** @param held se o botão está apertado: a barra vai para a direita; solto, volta para a esquerda */
    public void step(boolean held) {
        if (state != State.PLAYING) {
            return;
        }
        tick++;
        barSpeed = (barSpeed + (held ? PUSH : -PUSH)) * DRAG;
        bar += barSpeed;
        float last = 1 - rules.bar;
        if (bar < 0 || bar > last) {
            bar = Mth.clamp(bar, 0, last);
            barSpeed *= BOUNCE;
        }
        if (--rest <= 0) {
            rest = Math.max(4, Math.round(rules.patience * (0.5F + random.nextFloat())));
            goal = 0.05F + 0.9F * random.nextFloat();
        }
        fish += Mth.clamp((goal - fish) * 0.14F, -rules.speed, rules.speed);
        if (isOn()) {
            progress += rules.gain;
        } else if (tick > GRACE) {
            progress -= rules.loss;
            perfect = false;
        }
        progress = Math.min(progress, 1);
        if (progress >= 1) {
            state = State.WON;
        } else if (progress <= 0 || tick >= MAX_TICKS) {
            progress = Math.max(progress, 0);
            state = State.LOST;
        }
    }

    /** Refaz uma partida. {@code toggles} são os ticks em que o botão mudou, a partir de solto. */
    public static FishingGame replay(long seed, Rules rules, List<Integer> toggles) {
        FishingGame game = new FishingGame(seed, rules);
        boolean held = false;
        int next = 0;
        while (game.state == State.PLAYING) {
            while (next < toggles.size() && toggles.get(next) <= game.tick) {
                held = !held;
                next++;
            }
            game.step(held);
        }
        return game;
    }

    public boolean isOn() {
        return fish >= bar && fish <= bar + rules.bar;
    }

    public Rules rules() {
        return rules;
    }

    public int tick() {
        return tick;
    }

    /** A ponta esquerda da barra. */
    public float bar() {
        return bar;
    }

    public float barSpeed() {
        return barSpeed;
    }

    public float fish() {
        return fish;
    }

    public float progress() {
        return progress;
    }

    /** O peixe nunca saiu da barra. */
    public boolean isPerfect() {
        return perfect;
    }

    public State state() {
        return state;
    }
}
