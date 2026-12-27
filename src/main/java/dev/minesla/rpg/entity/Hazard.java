package dev.minesla.rpg.entity;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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
        VOID_RIFT(5.0F, 60, true, 0xA030F0, 0xF0B8FF),
        ICE_SPIKE(1.3F, 26, false, 0x5FC8FF, 0xE6FAFF),
        SPORES(2.2F, 80, true, 0x9AC83C, 0xE8FF9A),
        /** Prende os pés de quem pisa. */
        WEB(1.9F, 110, true, 0xE8DCE4, 0xFFFFFF),
        LIGHTNING(1.7F, 9, false, 0xFFE23C, 0xFFFFE0),
        /** A vida que tira vai para o dono. */
        BLOOD(1.8F, 80, true, 0xC01028, 0xFF6078),
        GEYSER(1.6F, 16, false, 0x2FA8E0, 0xD0F8FF),
        CLOCK(2.3F, 14, false, 0xE8A83C, 0xFFF0C0),
        ECLIPSE(2.1F, 16, false, 0x7A3CD0, 0xFFE0A0),
        /** Pedra que cai do teto. */
        DEBRIS(1.3F, 22, false, 0xB08A60, 0xFFE8C8),
        /** O chão que o sopro do Dragão do Vazio deixa queimando. */
        VOID_POOL(2.3F, 70, true, 0x8A2CE0, 0xF0B8FF);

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
                case VOID_RIFT, VOID_POOL -> ParticleTypes.PORTAL;
                case SPORES -> ParticleTypes.SPORE_BLOSSOM_AIR;
                case WEB -> ParticleTypes.WHITE_ASH;
                case BLOOD -> ParticleTypes.CRIMSON_SPORE;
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
                case ARCANE_RUNE, STAR, CLOCK, ECLIPSE -> SkillCast.pushAway(position(), target, 0.4, 0.35);
                case ICE_SPIKE -> {
                    SkillCast.pushAway(position(), target, 0.2, 0.5);
                    afflict(target, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
                }
                case SPORES -> afflict(target, MobEffects.POISON, 60, 0);
                case WEB -> afflict(target, MobEffects.MOVEMENT_SLOWDOWN, 25, 3);
                case LIGHTNING -> SkillCast.pushAway(position(), target, 0.3, 0.3);
                case BLOOD -> owner.heal(owner.getMaxHealth() * 0.004F);
                case GEYSER -> SkillCast.pushAway(position(), target, 0.15, 0.95);
                case VOID_RIFT, DEBRIS, VOID_POOL -> { }
            }
        }
    }

    private static void afflict(LivingEntity target, Holder<MobEffect> effect, int ticks, int level) {
        target.addEffect(new MobEffectInstance(effect, ticks, level, false, true, true));
    }

    private List<LivingEntity> targets(double radius) {
        double height = kind() == Kind.FIRE_PILLAR || kind() == Kind.GEYSER || kind() == Kind.LIGHTNING ? 5 : kind().lasting && kind() != Kind.VOID_RIFT ? 1.2 : 3;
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
            case VOID_POOL -> sound(SoundEvents.SOUL_ESCAPE.value(), 1.4F, 0.5F);
            case VOID_RIFT -> sound(SoundEvents.PORTAL_TRIGGER, 0.5F, 1.6F);
            case ICE_SPIKE -> {
                particles(ParticleTypes.SNOWFLAKE, position().add(0, 0.8, 0), 14, 0.5, 0.1);
                sound(SoundEvents.GLASS_BREAK, 1.0F, 0.7F);
            }
            case SPORES -> sound(SoundEvents.FUNGUS_BREAK, 1.2F, 0.6F);
            case WEB -> sound(SoundEvents.COBWEB_PLACE, 1.4F, 0.7F);
            case LIGHTNING -> {
                particles(ParticleTypes.ELECTRIC_SPARK, position().add(0, 0.5, 0), 24, 0.6, 0.3);
                sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7F, 1.3F);
            }
            case BLOOD -> sound(SoundEvents.HONEY_BLOCK_PLACE, 1.4F, 0.5F);
            case GEYSER -> {
                particles(ParticleTypes.SPLASH, position().add(0, 0.5, 0), 30, 0.7, 0.3);
                sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0F, 0.8F);
            }
            case CLOCK -> {
                particles(ParticleTypes.WAX_ON, position().add(0, 0.5, 0), 16, 0.8, 0.2);
                sound(SoundEvents.BELL_BLOCK, 1.0F, 1.7F);
            }
            case ECLIPSE -> {
                particles(ParticleTypes.SQUID_INK, position().add(0, 0.6, 0), 8, 0.5, 0.05);
                sound(SoundEvents.WARDEN_SONIC_BOOM, 0.4F, 1.6F);
            }
            case DEBRIS -> {
                particles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()), position().add(0, 0.4, 0), 24, 0.5, 0.1);
                sound(SoundEvents.DEEPSLATE_BREAK, 1.6F, 0.6F);
            }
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
