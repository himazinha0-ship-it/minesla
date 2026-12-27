package dev.minesla.rpg.kingdom.wild;

import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Passeia pelo ar de um ponto a outro, sempre acima de alguma ilha; o caminho entre elas pode ser sobre o vazio. */
final class DriftGoal extends Goal {
    private static final int TRIES = 12;
    /** Desiste de um ponto que não alcançou neste tempo. */
    private static final int PATIENCE = 600;

    private final Mob mob;
    private final double low;
    private final double high;
    private final double reach;
    private final double speed;
    private @Nullable Vec3 goal;
    private int left;

    /**
     * @param low   altura mínima sobre o chão do destino
     * @param reach distância máxima até o próximo destino
     * @param speed blocos por tick
     */
    DriftGoal(Mob mob, double low, double high, double reach, double speed) {
        this.mob = mob;
        this.low = low;
        this.high = high;
        this.reach = reach;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        goal = mob.getTarget() == null ? pick() : null;
        return goal != null;
    }

    private @Nullable Vec3 pick() {
        RandomSource random = mob.getRandom();
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double far = reach * (0.3 + 0.7 * random.nextDouble());
            double x = mob.getX() + Math.cos(angle) * far;
            double z = mob.getZ() + Math.sin(angle) * far;
            int ground = Sky.ground(mob.level(), x, z);
            if (ground != Integer.MIN_VALUE && !Sky.isInKingdom(mob.level(), x, z)) {
                return new Vec3(x, ground + Mth.lerp(random.nextDouble(), low, high), z);
            }
        }
        return null;
    }

    @Override
    public void start() {
        left = PATIENCE;
        mob.getNavigation().stop();
    }

    @Override
    public boolean canContinueToUse() {
        return goal != null && mob.getTarget() == null && --left > 0 && mob.position().distanceToSqr(goal) > 4;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (goal != null) {
            Sky.drift(mob, goal, speed);
        }
    }
}
