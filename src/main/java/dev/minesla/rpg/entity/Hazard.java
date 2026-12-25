package dev.minesla.rpg.entity;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Perigo marcado no chão: avisa com um círculo e depois acontece. Usado pelos bosses e pelas armas deles. */
public final class Hazard extends Entity {
    public enum Kind {
        TOMBSTONE(1.3F, 36, false, 0x4CF0A0, 0xE0FFEE),
        ARCANE_RUNE(1.9F, 10, false, 0x9A6CFF, 0xF0E4FF),
        FIRE_PILLAR(1.6F, 14, false, 0xFF6A10, 0xFFE09A),
        STAR(2.0F, 10, false, 0x6FA8FF, 0xF0F8FF),
        FISSURE(1.3F, 60, true, 0xFF5A08, 0xFFD27A),
        ASH(1.7F, 70, true, 0xFF7A3C, 0xFFC890),
        VOID_RIFT(5.0F, 60, true, 0xA030F0, 0xF0B8FF);

        private final float radius;
        private final int life;
        private final boolean lasting;
        private final int color;
        private final int light;

        Kind(float radius, int life, boolean lasting, int color, int light) {
            this.radius = radius;
            this.life = life;
            this.lasting = lasting;
            this.color = color;
            this.light = light;
        }

        public float radius() {
            return radius;
        }

        /** Ticks que o perigo ainda aparece depois do aviso. */
        public int life() {
            return life;
        }

        public int color() {
            return color;
        }

        public int light() {
            return light;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Hazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(Hazard.class, EntityDataSerializers.INT);
    private static final int LASTING_INTERVAL = 10;

    private LivingEntity owner;
    private float damage;

    public Hazard(EntityType<? extends Hazard> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param delay ticks de aviso antes de acontecer */
    public static void spawn(LivingEntity owner, Kind kind, Vec3 at, int delay, float damage) {
        Hazard hazard = new Hazard(ModEntities.HAZARD.get(), owner.level());
        hazard.owner = owner;
        hazard.damage = damage;
        hazard.entityData.set(KIND, kind.ordinal());
        hazard.entityData.set(DELAY, delay);
        hazard.moveTo(at.x, at.y, at.z, owner.getRandom().nextFloat() * 360, 0);
        owner.level().addFreshEntity(hazard);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public int delay() {
        return entityData.get(DELAY);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        int age = tickCount - delay();
        if (age > kind().life || owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != level()) {
            discard();
            return;
        }
        if (age == 0) {
            begin();
        }
        if (age < 0) {
            return;
        }
        if (kind() == Kind.VOID_RIFT) {
            for (LivingEntity target : targets(kind().radius)) {
                Vec3 way = position().subtract(target.position());
                if (way.length() > 0.8) {
                    SkillCast.pushAway(target.position().add(way), target, 0.13, 0);
                }
            }
        }
        if (kind().lasting ? age % LASTING_INTERVAL == 0 : age == 0) {
            strike();
        }
        if (kind().lasting) {
            particles(switch (kind()) {
                case ASH -> ParticleTypes.WHITE_ASH;
                case VOID_RIFT -> ParticleTypes.PORTAL;
                default -> ParticleTypes.FLAME;
            }, position().add(0, 0.2, 0), 2, kind().radius * 0.4, 0.02);
        }
    }

    private void strike() {
        double reach = kind() == Kind.VOID_RIFT ? 2 : kind().radius;
        for (LivingEntity target : targets(reach)) {
            if (!Foes.hurt(owner, this, target, damage)) {
                continue;
            }
            switch (kind()) {
                case TOMBSTONE -> SkillCast.pushAway(position(), target, 0.2, 0.75);
                case FIRE_PILLAR -> {
                    SkillCast.pushAway(position(), target, 0.2, 0.45);
                    target.igniteForSeconds(4);
                }
                case FISSURE, ASH -> target.igniteForSeconds(2);
                case ARCANE_RUNE, STAR -> SkillCast.pushAway(position(), target, 0.4, 0.35);
                case VOID_RIFT -> { }
            }
        }
    }

    private List<LivingEntity> targets(double radius) {
        double height = kind() == Kind.FIRE_PILLAR ? 5 : kind().lasting && kind() != Kind.VOID_RIFT ? 1.2 : 3;
        AABB area = new AABB(getX() - radius, getY() - 0.8, getZ() - radius, getX() + radius, getY() + height, getZ() + radius);
        return Foes.in(owner, area).stream().filter(target ->
                target.position().subtract(position()).horizontalDistance() <= radius + target.getBbWidth() / 2).toList();
    }

    private void begin() {
        switch (kind()) {
            case TOMBSTONE -> {
                particles(ParticleTypes.SOUL, position(), 8, 0.4, 0.05);
                sound(SoundEvents.DEEPSLATE_BREAK, 1.4F, 0.5F);
            }
            case ARCANE_RUNE -> {
                particles(ParticleTypes.WITCH, position().add(0, 0.8, 0), 16, 0.6, 0.1);
                sound(SoundEvents.AMETHYST_BLOCK_BREAK, 1.2F, 0.6F);
            }
            case FIRE_PILLAR -> {
                particles(ParticleTypes.LAVA, position(), 8, 0.4, 0);
                sound(SoundEvents.FIRECHARGE_USE, 0.8F, 0.6F);
            }
            case STAR -> {
                particles(ParticleTypes.END_ROD, position().add(0, 0.5, 0), 18, 0.3, 0.15);
                sound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.5F);
            }
            case FISSURE -> sound(SoundEvents.LAVA_POP, 1.2F, 0.6F);
            case ASH -> sound(SoundEvents.FIRE_AMBIENT, 0.8F, 0.7F);
            case VOID_RIFT -> sound(SoundEvents.PORTAL_TRIGGER, 0.5F, 1.6F);
        }
    }

    private void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, 0.2, spread, speed);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(DELAY, 20);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }
}
