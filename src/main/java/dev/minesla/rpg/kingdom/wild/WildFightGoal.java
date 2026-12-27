package dev.minesla.rpg.kingdom.wild;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Persegue o alvo e usa os golpes de {@link WildFight}. */
final class WildFightGoal extends Goal {
    /** Distância em que ele para de andar e só golpeia. */
    static final double CLOSE = 1.1;
    /** O arqueiro para a esta distância e recua se o alvo chegar à segunda. */
    private static final double SHOOTING = 11;
    private static final double TOO_CLOSE = 5;

    private final Mob mob;
    private final WildFight fight;
    private final double speed;

    WildFightGoal(Mob mob, WildFight fight, double speed) {
        this.mob = mob;
        this.fight = fight;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.setAggressive(true);
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.getNavigation().stop();
        fight.cancel();
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        if (!fight.isAttacking()) {
            mob.getLookControl().setLookAt(target, 30, 30);
            WildKind kind = ((Wild) mob).kind();
            if (mob instanceof WildMonster monster && monster.swim() != null && monster.swim().move(target)) {
                fight.tick(target);
                return;
            }
            if (kind.flies()) {
                fight.circle(target);
            } else if (kind.keepsAway() && fight.distanceTo(target) <= SHOOTING && mob.hasLineOfSight(target)) {
                mob.getNavigation().stop();
                fight.turnTo(target.position());
                if (fight.distanceTo(target) < TOO_CLOSE) {
                    mob.getMoveControl().strafe(-0.7F, 0);
                }
            } else if (fight.distanceTo(target) <= CLOSE) {
                mob.getNavigation().stop();
                fight.turnTo(target.position());
            } else if (mob.tickCount % 5 == 0 || mob.getNavigation().isDone()) {
                Vec3 way = fight.approach(target);
                if (way == null) {
                    mob.getNavigation().stop();
                } else if (way.equals(target.position()) || !mob.getNavigation().moveTo(way.x, way.y, way.z, speed)) {
                    mob.getNavigation().moveTo(target, speed);
                }
            }
        }
        fight.tick(target);
    }
}
