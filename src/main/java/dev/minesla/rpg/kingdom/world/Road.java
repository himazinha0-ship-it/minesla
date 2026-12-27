package dev.minesla.rpg.kingdom.world;

import java.util.function.ToDoubleBiFunction;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;

/**
 * Uma estrada entre dois pontos. A linha faz curvas largas, que somem perto das duas pontas, e sai só da semente: quem constrói e quem
 * viaja por ela chegam ao mesmo lugar.
 *
 * @param grade altura do leito a cada {@link #STEP} blocos, nas estradas que cortam morros e passam por cima de vales; {@code null} nas
 *              que só seguem o chão
 */
public record Road(long seed, double x0, double z0, double x1, double z1, float @Nullable [] grade) {
    static final int STEP = 16;
    /** Um pouco acima do mar. */
    private static final int LOWEST = 64;

    Road(long seed, double x0, double z0, double x1, double z1) {
        this(seed, x0, z0, x1, z1, null);
    }

    /** A mesma estrada com o leito nivelado: a altura do terreno, sem os sobe e desce curtos. */
    Road graded(ToDoubleBiFunction<Integer, Integer> height) {
        int count = (int) (length() / STEP) + 2;
        double[] raw = new double[count];
        for (int i = 0; i < count; i++) {
            Vec2 at = at(i * STEP);
            raw[i] = Math.max(LOWEST, height.applyAsDouble((int) at.x, (int) at.y));
        }
        float[] smooth = new float[count];
        for (int i = 0; i < count; i++) {
            double sum = 0;
            int window = Math.min(3, Math.min(i, count - 1 - i));
            for (int j = -window; j <= window; j++) {
                sum += raw[i + j];
            }
            smooth[i] = (float) (sum / (2 * window + 1));
        }
        return new Road(seed, x0, z0, x1, z1, smooth);
    }

    /** A altura do leito perto daquele ponto. Só nas estradas niveladas. */
    int grade(double x, double z) {
        double along = Math.clamp(((x - x0) * (x1 - x0) + (z - z0) * (z1 - z0)) / length() / STEP, 0, grade.length - 1.001);
        int i = (int) along;
        return (int) Math.round(Hash.lerp(along - i, grade[i], grade[i + 1]));
    }

    public double length() {
        return Math.hypot(x1 - x0, z1 - z0);
    }

    private double bend(double along, double length) {
        double calm = Math.min(1, Math.min(along, length - along) / 500);
        return ((Hash.smooth(seed + 50, along, 0, 260) - 0.5) * 150 + (Hash.smooth(seed + 60, along, 0, 70) - 0.5) * 30) * calm;
    }

    /** Distância de um ponto até a estrada, ou o maior número se ele passa das pontas. */
    double offset(double x, double z) {
        double dx = x1 - x0;
        double dz = z1 - z0;
        double length = Math.hypot(dx, dz);
        double along = ((x - x0) * dx + (z - z0) * dz) / length;
        if (along < 0 || along > length) {
            return Double.MAX_VALUE;
        }
        double side = ((x - x0) * -dz + (z - z0) * dx) / length;
        return Math.abs(side - bend(along, length));
    }

    /** O meio da estrada a {@code along} blocos do começo, em linha reta. */
    public Vec2 at(double along) {
        double length = length();
        double way = Math.clamp(along, 0, length);
        double dx = (x1 - x0) / length;
        double dz = (z1 - z0) / length;
        double bend = bend(way, length);
        return new Vec2((float) (x0 + dx * way - dz * bend), (float) (z0 + dz * way + dx * bend));
    }
}
