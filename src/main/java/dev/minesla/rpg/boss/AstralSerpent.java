package dev.minesla.rpg.boss;

import dev.minesla.rpg.combat.skill.SkillCast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/**
 * A Serpente voa sem colidir com blocos e o corpo segue o caminho da cabeça.
 *
 * <p>Depois de cada mordida ela passa rente ao chão, que é a hora de bater com armas curtas. O corpo inteiro recebe golpes.
 */
public final class AstralSerpent extends BossEntity {
    /** Igual a SEGMENTS em tools/gerar_chefes.py. */
    public static final int SEGMENTS = 16;
    public static final float SCALE = 1.5F;
    private static final double SPACING = 0.86 * SCALE;
    private static final double CRUISE_HEIGHT = 6;

    private static final class Segment extends PartEntity<AstralSerpent> {
        private final EntityDimensions size;

        private Segment(AstralSerpent parent, float width) {
            super(parent);
            size = EntityDimensions.scalable(width, width);
            refreshDimensions();
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {}

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}

        @Override
        public boolean isPickable() {
            return true;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return !isInvulnerableTo(source) && getParent().hurt(source, amount);
        }

        @Override
        public boolean is(Entity entity) {
            return this == entity || getParent() == entity;
        }

        @Override
        public EntityDimensions getDimensions(Pose pose) {
            return size;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    private final Segment[] segments = new Segment[SEGMENTS];
    /** Por onde a cabeça passou, do mais novo ao mais antigo. */
    private final List<Vec3> path = new ArrayList<>();
    private final Set<LivingEntity> bitten = new HashSet<>();
    private Vec3 dive = Vec3.ZERO;

    public AstralSerpent(EntityType<? extends BossEntity> type, Level level, BossKind kind) {
        super(type, level, kind);
        for (int i = 0; i < SEGMENTS; i++) {
            segments[i] = new Segment(this, (1.15F - 0.045F * i) * SCALE);
        }
        // As partes precisam dos números seguintes ao da cabeça para o cliente saber quem é quem.
        setId(ENTITY_COUNTER.getAndAdd(SEGMENTS + 1) + 1);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (segments != null) {
            for (int i = 0; i < SEGMENTS; i++) {
                segments[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return segments;
    }

    @Override
    protected boolean isFlying() {
        return true;
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (path.isEmpty()) {
            // Nasce esticada para trás e para baixo.
            for (int i = 0; i < SEGMENTS * 4; i++) {
                path.add(position().subtract(forward().scale(i * 0.4)));
            }
        }
        if (path.getFirst().distanceToSqr(position()) > 0.01) {
            path.addFirst(position());
            if (path.size() > 200) {
                path.removeLast();
            }
        }
        for (int i = 0; i < SEGMENTS; i++) {
            Vec3 at = bodyAt((i + 1) * SPACING, 1).add(0, getBbHeight() / 2 - segments[i].getBbHeight() / 2, 0);
            segments[i].xo = segments[i].getX();
            segments[i].yo = segments[i].getY();
            segments[i].zo = segments[i].getZ();
            segments[i].setPos(at);
        }
    }

    /** Ponto do corpo a certa distância da cabeça. */
    private Vec3 bodyAt(double distance, float partialTick) {
        Vec3 from = getPosition(partialTick);
        for (Vec3 to : path) {
            double step = from.distanceTo(to);
            if (step >= distance) {
                return from.lerp(to, distance / step);
            }
            distance -= step;
            from = to;
        }
        return from;
    }

    /** Posição da peça em relação à cabeça: 0 é a cabeça, 1 a {@link #SEGMENTS} são os segmentos. */
    public Vec3 offset(int index, float partialTick) {
        return index <= 0 ? Vec3.ZERO : bodyAt(index * SPACING, partialTick).subtract(getPosition(partialTick));
    }

    /** Enrola o corpo em um círculo, para caber no desenho do Bestiário. Só para uma serpente que não está no mundo. */
    public void coil(double radius) {
        path.clear();
        for (double walked = 0; walked <= (SEGMENTS + 2) * SPACING; walked += 0.4) {
            double angle = walked / radius;
            path.add(position().add(radius * Math.sin(angle), walked * 0.12, radius * (Math.cos(angle) - 1)));
        }
    }

    // Voo

    @Override
    protected void idle(@Nullable LivingEntity target) {
        circle(CRUISE_HEIGHT, 0.32, 10);
    }

    @Override
    protected void approach(LivingEntity target) {
        circle(CRUISE_HEIGHT, phase() == 2 ? 0.52 : 0.42, 10);
    }

    @Override
    protected void during(LivingEntity target, Move move, int age) {
        switch (move.animation()) {
            case "bite" -> {
                if (age < 14) {
                    // Ergue-se e mira. Depois disso a direção não muda mais.
                    fly(position().add(0, 3, 0).add(position().subtract(target.position()).normalize()), 0.25, 0.2);
                    dive = target.position();
                    bitten.clear();
                } else if (age < 34) {
                    Vec3 way = dive.subtract(position());
                    fly(way.lengthSqr() < 4 ? position().add(forward().scale(4)) : dive.add(0, 0.2, 0), 1.05, 0.35);
                    bite(1.4F);
                } else {
                    // Cansada, rasteja perto do chão.
                    fly(clamp(center().add(position().subtract(center()).yRot(0.5F).multiply(0.7, 0, 0.7)).add(0, 0.4, 0), 3), 0.2, 0.15);
                }
            }
            case "breath" -> {
                circle(4, 0.12, 9);
                face(target.position());
            }
            case "coil" -> {
                circle(0.3, 0.75, 4.5 + 7 * Math.abs(Mth.sin(age * 0.05F)));
                if (age % 16 == 0) {
                    bitten.clear();
                }
                bite(0.9F);
            }
            default -> circle(CRUISE_HEIGHT + 2, 0.4, 7);
        }
    }

    private void circle(double height, double speed, double radius) {
        Vec3 out = position().subtract(center()).multiply(1, 0, 1);
        out = out.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : out.normalize();
        Vec3 next = center().add(out.yRot(-0.45F).scale(radius)).add(0, height + Mth.sin(tickCount * 0.05F), 0);
        fly(clamp(next, 2), speed, 0.18);
    }

    private void fly(Vec3 goal, double speed, double agility) {
        Vec3 way = goal.subtract(position());
        Vec3 wanted = way.lengthSqr() < 0.04 ? Vec3.ZERO : way.normalize().scale(speed);
        Vec3 motion = getDeltaMovement().lerp(wanted, agility);
        setDeltaMovement(motion);
        if (motion.lengthSqr() > 0.001) {
            face(position().add(motion));
        }
    }

    private void face(Vec3 point) {
        turnTo(point, 25);
        Vec3 way = point.subtract(position());
        setXRot(Mth.approachDegrees(getXRot(), (float) -Math.toDegrees(Mth.atan2(way.y, way.horizontalDistance())), 12));
    }

    private void bite(float strength) {
        List<AABB> body = new ArrayList<>(List.of(getBoundingBox().inflate(0.7).move(forward().scale(1.2))));
        for (int i = 0; i < 6; i++) {
            body.add(segments[i].getBoundingBox());
        }
        for (AABB box : body) {
            for (LivingEntity target : Foes.in(this, box)) {
                if (bitten.add(target) && strike(this, target, power() * strength)) {
                    SkillCast.pushAway(position(), target, 0.7, 0.4);
                }
            }
        }
    }
}
