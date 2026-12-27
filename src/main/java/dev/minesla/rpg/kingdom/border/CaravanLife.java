package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.border.Caravan.Goods;
import dev.minesla.rpg.kingdom.border.Caravan.State;
import java.util.List;
import net.minecraft.util.RandomSource;

/** A vida das caravanas que ninguém está vendo: uma conta que não carrega nada do mundo. */
public final class CaravanLife {
    /** Blocos por tick, no passo dos bois. */
    static final double PACE = 0.16;
    static final int DAY = 24000;
    /** De quanto em quanto tempo a estrada pode dar errado. */
    private static final int STRIDE = 100;
    private static final double DANGER = 0.0004;
    /** Em guerra, as estradas do posto disputado ficam quase sem vigia. */
    private static final double WAR_DANGER = 0.0014;
    private static final float GUARDS_WIN = 0.55F;

    /** O que muda no mundo quando algo acontece com uma caravana. */
    public interface World {
        double length(int post);

        boolean isAtWar(int post);

        List<Goods> load(Caravan caravan);

        void arrived(Caravan caravan);

        void robbed(Caravan caravan);

        /** Os guardas venceram sozinhos. */
        void held(Caravan caravan);
    }

    private final World world;
    private final RandomSource random;

    public CaravanLife(World world, RandomSource random) {
        this.world = world;
        this.random = random;
    }

    /** Na primeira vez, espalha todas pelas estradas. */
    public void settle(List<Caravan> caravans) {
        for (Caravan caravan : caravans) {
            caravan.along = world.length(caravan.post()) * (0.1 + 0.8 * random.nextDouble());
            caravan.outward = random.nextBoolean();
            depart(caravan);
        }
    }

    public void pass(Caravan caravan, int ticks) {
        int left = ticks;
        while (left > 0) {
            int step = Math.min(STRIDE, left);
            left -= step;
            if (caravan.state == State.TRAVELING) {
                if (move(caravan, step)) {
                    continue;
                }
                if (random.nextDouble() < danger(caravan) * step / STRIDE) {
                    settleAmbush(caravan);
                }
            } else {
                caravan.left -= step;
                if (caravan.left <= 0) {
                    depart(caravan);
                }
            }
        }
    }

    double danger(Caravan caravan) {
        return world.isAtWar(caravan.post()) ? WAR_DANGER : DANGER;
    }

    /** Anda na estrada. Devolve {@code true} se chegou. */
    boolean move(Caravan caravan, double ticks) {
        double length = world.length(caravan.post());
        caravan.along = Math.clamp(caravan.along + (caravan.outward ? 1 : -1) * ticks * PACE, 0, length);
        if (caravan.along > 0 && caravan.along < length || caravan.outward != caravan.along >= length) {
            return false;
        }
        world.arrived(caravan);
        caravan.outward = !caravan.outward;
        caravan.state = State.RESTING;
        caravan.left = DAY / 6 + random.nextInt(DAY / 6);
        return true;
    }

    /** Um assalto longe de todos. */
    void settleAmbush(Caravan caravan) {
        if (random.nextFloat() < GUARDS_WIN * caravan.guards / Caravan.GUARDS) {
            world.held(caravan);
        } else {
            lose(caravan);
        }
    }

    /** A carga se foi. O país leva de dois a três dias para mandar outra. */
    void lose(Caravan caravan) {
        world.robbed(caravan);
        caravan.state = State.LOST;
        caravan.left = DAY * 2 + random.nextInt(DAY);
        caravan.home(world.length(caravan.post()));
    }

    private void depart(Caravan caravan) {
        caravan.state = State.TRAVELING;
        caravan.guards = Caravan.GUARDS;
        caravan.cargo = new java.util.ArrayList<>(world.load(caravan));
    }
}
