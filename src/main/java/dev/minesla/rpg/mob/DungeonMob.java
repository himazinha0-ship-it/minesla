package dev.minesla.rpg.mob;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.TerrainBreaker;
import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.network.ArcPayload;
import dev.minesla.rpg.registry.ModEffects;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Mob de dungeon: golpes anunciados por animação, que podem ser aparados, e dano ajustado ao nível do jogador. */
public final class DungeonMob extends Monster implements GeoEntity, Foes.Striker {
    private static final EntityDataAccessor<Boolean> SPAWNING =
            SynchedEntityData.defineId(DungeonMob.class, EntityDataSerializers.BOOLEAN);
    public static final int SPAWN_TICKS = 20;
    private static final double SIGHT = 24;
    /** Mais brando que nos bosses: ficar forte precisa aparecer contra os mobs comuns. */
    private static final float TOUGHNESS_AT_MAX_LEVEL = 3;
    private static final float DAMAGE_AT_MAX_LEVEL = 2;

    private final MobKind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<MobAttack, Integer> readyAt = new HashMap<>();
    /** Quem já foi atingido pelo salto ou mergulho em andamento. */
    private final Set<Entity> rammed = new HashSet<>();

    private @Nullable MobAttack attack;
    private int attackAge;
    private int pause = 15;
    private int spawning = SPAWN_TICKS;

    public DungeonMob(EntityType<? extends DungeonMob> type, Level level, MobKind kind) {
        super(type, level);
        this.kind = kind;
        xpReward = 8;
        setNoGravity(kind.flies());
        if (!level.isClientSide) {
            goalSelector.addGoal(0, new FloatGoal(this));
        }
    }

    public static AttributeSupplier.Builder attributes(MobKind kind) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.MOVEMENT_SPEED, kind.speed).add(Attributes.FOLLOW_RANGE, SIGHT).add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.health >= 40 ? 0.6 : 0.1);
    }

    public MobKind kind() {
        return kind;
    }

    /** Versão maior e mais resistente, que guarda o tesouro. */
    public void makeChampion() {
        scaleBase(getAttribute(Attributes.MAX_HEALTH), 2);
        scaleBase(getAttribute(Attributes.SCALE), 1.25);
        setHealth(getMaxHealth());
        xpReward *= 2;
    }

    private static void scaleBase(AttributeInstance attribute, double factor) {
        attribute.setBaseValue(attribute.getBaseValue() * factor);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPAWNING, true);
    }

    // Luta

    @Override
    protected void customServerAiStep() {
        if (spawning > 0) {
            if (--spawning == 0) {
                entityData.set(SPAWNING, false);
            }
            particles(ParticleTypes.SOUL, position().add(0, 0.2, 0), 1, 0.3, 0.02);
            return;
        }
        LivingEntity target = pickTarget();
        setTarget(target);
        if (target == null) {
            cancelAttack();
            hover(null);
            return;
        }
        MobAttack current = attack;
        if (current != null) {
            getNavigation().stop();
            if (attackAge < current.lock()) {
                turnTo(target.position());
            }
            if (!current.animation().equals("dive") || attackAge < current.lock()) {
                hover(null);
            }
            current.action().tick(this, target, attackAge);
            // O golpe pode ter acertado um parry, que o cancela no meio deste mesmo tick.
            if (attack == current && ++attackAge >= current.length()) {
                attack = null;
                pause = 6 + random.nextInt(12);
            }
            return;
        }
        approach(target);
        if (--pause <= 0) {
            choose(target);
        }
    }

    private @Nullable LivingEntity pickTarget() {
        LivingEntity current = getTarget();
        if (current != null && current.isAlive() && current.canBeSeenAsEnemy() && distanceTo(current) < SIGHT && tickCount % 100 != 0) {
            return current;
        }
        if (tickCount % 5 != 0) {
            return null;
        }
        return level().getNearestPlayer(getX(), getY(), getZ(), SIGHT,
                entity -> entity instanceof Player player && player.isAlive() && player.canBeSeenAsEnemy());
    }

    private void choose(LivingEntity target) {
        double distance = Math.max(0, distanceTo(target) - getBbWidth() / 2);
        List<MobAttack> options = MobAttacks.of(kind).stream().filter(option -> distance >= option.min() && distance <= option.max()
                && readyAt.getOrDefault(option, 0) <= tickCount).toList();
        if (options.isEmpty() || !hasLineOfSight(target)) {
            pause = 4;
            return;
        }
        begin(options.get(random.nextInt(options.size())));
    }

    /** Começa um golpe. Público para os testes e para as cenas de demonstração. */
    public void begin(MobAttack chosen) {
        attack = chosen;
        attackAge = 0;
        rammed.clear();
        readyAt.put(chosen, tickCount + chosen.length() + chosen.cooldown());
        triggerAnim("main", chosen.animation());
    }

    private void cancelAttack() {
        attack = null;
    }

    private void approach(LivingEntity target) {
        turnTo(target.position());
        if (kind.flies()) {
            hover(target);
            return;
        }
        double distance = distanceTo(target) - getBbWidth() / 2;
        if (distance > kind.range) {
            if (tickCount % 5 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(target, 1);
            }
        } else {
            getNavigation().stop();
            if (kind.range > 4 && distance < kind.range - 3) {
                getMoveControl().strafe(-0.6F, 0);
            }
        }
    }

    /** Voadores flutuam em volta do alvo, um pouco acima dele. Sem alvo, só freiam. */
    private void hover(@Nullable LivingEntity target) {
        if (!kind.flies()) {
            return;
        }
        Vec3 wanted = Vec3.ZERO;
        if (target != null) {
            Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? forward().reverse() : away.normalize();
            Vec3 goal = target.position().add(away.yRot(0.35F).scale(kind.range)).add(0, 1.3 + Math.sin(tickCount * 0.08) * 0.4, 0);
            Vec3 way = goal.subtract(position());
            double speed = getAttributeValue(Attributes.MOVEMENT_SPEED);
            wanted = way.length() > 1 ? way.normalize().scale(speed) : way.scale(speed);
        }
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.15));
    }

    private void turnTo(Vec3 point) {
        float wanted = (float) Math.toDegrees(Mth.atan2(point.z - getZ(), point.x - getX())) - 90;
        float yaw = Mth.approachDegrees(getYRot(), wanted, 16);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    Vec3 forward() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    // Golpes

    private float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    void sweep(double range, double degrees, float strength, double push) {
        double limit = Math.cos(Math.toRadians(degrees / 2));
        double reach = range * getScale() + getBbWidth() / 2 + 0.3;
        for (LivingEntity target : Foes.in(this, getBoundingBox().inflate(reach, 1.5, reach))) {
            Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
            if (way.length() - target.getBbWidth() / 2 <= reach && (way.length() < 1 || way.normalize().dot(forward()) >= limit)) {
                hit(target, strength, push, 0.2);
            }
        }
    }

    /** Fere em volta de um ponto à frente. */
    void slam(double ahead, double radius, float strength) {
        Vec3 at = position().add(forward().scale(ahead));
        particles(ParticleTypes.EXPLOSION, at.add(0, 0.3, 0), 1, 0.2, 0);
        for (LivingEntity target : Foes.in(this, AABB.ofSize(at, radius * 2, 3, radius * 2))) {
            if (target.position().subtract(at).horizontalDistance() <= radius + target.getBbWidth() / 2) {
                hit(target, strength, 0.5, 0.35);
            }
        }
    }

    void leapAt(LivingEntity target) {
        Vec3 way = target.position().subtract(position());
        setDeltaMovement(way.x * 0.17, 0.38 + Math.max(0, way.y) * 0.1, way.z * 0.17);
        hasImpulse = true;
        sound(SoundEvents.GOAT_LONG_JUMP, 0.8F, 1.2F);
    }

    /** Fere quem encostar no corpo, uma vez por salto. */
    void ram(float strength) {
        for (LivingEntity target : Foes.in(this, getBoundingBox().inflate(0.45))) {
            if (attack != null && rammed.add(target)) {
                hit(target, strength, 0.5, 0.25);
            }
        }
    }

    private void hit(LivingEntity target, float strength, double push, double up) {
        if (strike(this, target, power() * strength)) {
            SkillCast.pushAway(position(), target, push, up);
            MobAttacks.afflict(this, target);
        }
    }

    @Override
    public boolean strike(Entity direct, LivingEntity target, float amount) {
        float scaled = target instanceof Player player ? amount * (1 + DAMAGE_AT_MAX_LEVEL * Foes.levelOf(player)) : amount;
        DamageSource source = direct == this ? damageSources().mobAttack(this)
                : new DamageSource(registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(MagicService.SPELL_DAMAGE), direct, this);
        return target.hurt(source, scaled);
    }

    void hazard(Hazard.Kind hazard, Vec3 at, int delay, float strength) {
        BlockPos below = TerrainBreaker.groundBelow(level(), at);
        Hazard.spawn(this, hazard, below == null ? at : new Vec3(at.x, below.getY() + 1, at.z), delay, power() * strength);
    }

    /** @param turn desvio em graus, para os leques */
    BossShot shoot(BossShot.Kind shot, LivingEntity target, float turn, double speed, float strength) {
        Vec3 from = getEyePosition().add(forward().scale(getBbWidth() / 2 + 0.3));
        Vec3 way = target.getBoundingBox().getCenter().subtract(from).yRot((float) Math.toRadians(turn));
        sound(SoundEvents.BLAZE_SHOOT, 0.6F, 1.4F);
        return BossShot.shoot(this, shot, from, way, speed, power() * strength);
    }

    /** Some e reaparece longe do alvo, se achar lugar. */
    void blinkAway(LivingEntity target) {
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            Vec3 to = target.position().add(Math.cos(angle) * 5, 0.1, Math.sin(angle) * 5);
            // Precisa enxergar o destino: assim ele nunca atravessa a parede da sala.
            boolean clear = level().clip(new ClipContext(getEyePosition(), to.add(0, 1, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
            if (clear && level().noCollision(this, getBoundingBox().move(to.subtract(position())))
                    && !level().noCollision(this, getBoundingBox().move(to.subtract(position())).move(0, -1, 0))) {
                particles(ParticleTypes.REVERSE_PORTAL, position().add(0, 1, 0), 30, 0.4, 0.1);
                teleportTo(to.x, to.y, to.z);
                sound(SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.2F);
                return;
            }
        }
    }

    // Efeitos

    void trail(float tilt, float from, float sweep, float reach) {
        PacketDistributor.sendToPlayersTrackingEntity(this,
                new ArcPayload(getId(), tilt, from, sweep, reach * 0.45F, reach + getBbWidth() / 2, kind.color()));
        sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 0.8F);
    }

    void thump() {
        particles(ParticleTypes.POOF, position().add(forward()).add(0, 0.2, 0), 8, 0.5, 0.03);
        sound(SoundEvents.MACE_SMASH_GROUND, 0.9F, 0.8F);
    }

    void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    // Vida

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (spawning > 0) {
                return false;
            }
            if (source.getEntity() instanceof Player player) {
                amount /= 1 + TOUGHNESS_AT_MAX_LEVEL * Foes.levelOf(player);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        boolean added = super.addEffect(effect, source);
        if (added && effect.is(ModEffects.STUNNED) && !level().isClientSide) {
            cancelAttack();
            pause = 10;
            stopTriggeredAnim("main", null);
        }
        return added;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            stopTriggeredAnim("main", null);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Spawning", spawning);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Spawning")) {
            spawning = tag.getInt("Spawning");
            entityData.set(SPAWNING, spawning > 0);
        }
        setNoGravity(kind.flies());
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return switch (kind) {
            case GRAVE_SOLDIER, BONE_CRAWLER, GRAVEDIGGER -> SoundEvents.SKELETON_AMBIENT;
            case WAILING_SOUL, RIFT_WEAVER -> SoundEvents.VEX_AMBIENT;
            case CORRUPTED_APPRENTICE, ASH_ACOLYTE, LOST_ASTRONOMER, FLAGELLANT -> SoundEvents.ILLUSIONER_AMBIENT;
            case HOMUNCULUS -> SoundEvents.ENDERMITE_AMBIENT;
            case LIVING_SPARK, CHARRED_GARGOYLE -> SoundEvents.BLAZE_AMBIENT;
            case EMBER_HOUND, DEVOURER -> SoundEvents.WOLF_GROWL;
            case SERPENT_HATCHLING, WANDERING_EYE -> SoundEvents.PHANTOM_AMBIENT;
            default -> null;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind) {
            case GRAVE_SOLDIER, BONE_CRAWLER, GRAVEDIGGER -> SoundEvents.SKELETON_HURT;
            case WAILING_SOUL, RIFT_WEAVER, HOMUNCULUS -> SoundEvents.VEX_HURT;
            case CORRUPTED_APPRENTICE, ASH_ACOLYTE, LOST_ASTRONOMER, FLAGELLANT -> SoundEvents.ILLUSIONER_HURT;
            case LIVING_GRIMOIRE -> SoundEvents.BOOK_PAGE_TURN;
            case LIVING_SPARK, CHARRED_GARGOYLE -> SoundEvents.BLAZE_HURT;
            case EMBER_HOUND, DEVOURER -> SoundEvents.RAVAGER_HURT;
            case SERPENT_HATCHLING, WANDERING_EYE -> SoundEvents.PHANTOM_HURT;
            case CRYSTAL_CRAB -> SoundEvents.AMETHYST_BLOCK_HIT;
            default -> SoundEvents.IRON_GOLEM_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (kind) {
            case GRAVE_SOLDIER, BONE_CRAWLER, GRAVEDIGGER -> SoundEvents.SKELETON_DEATH;
            case CORRUPTED_APPRENTICE, ASH_ACOLYTE, LOST_ASTRONOMER, FLAGELLANT -> SoundEvents.ILLUSIONER_DEATH;
            case LIVING_SPARK, CHARRED_GARGOYLE -> SoundEvents.BLAZE_DEATH;
            case CRYSTAL_CRAB -> SoundEvents.AMETHYST_CLUSTER_BREAK;
            case EMBER_HOUND, DEVOURER -> SoundEvents.RAVAGER_DEATH;
            case SERPENT_HATCHLING, WANDERING_EYE -> SoundEvents.PHANTOM_DEATH;
            case SLAG_GOLEM, ENCHANTED_ARMOR, CELESTIAL_AUTOMATON, INFERNAL_SMITH, WALKING_CENSER, VOID_SENTINEL -> SoundEvents.IRON_GOLEM_DEATH;
            default -> SoundEvents.VEX_DEATH;
        };
    }

    // Animação

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<DungeonMob> controller = new AnimationController<>(this, "main", 3, state -> {
            DungeonMob mob = state.getAnimatable();
            if (mob.isDeadOrDying()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("death"));
            }
            if (mob.entityData.get(SPAWNING)) {
                return state.setAndContinue(RawAnimation.begin().thenPlay("spawn"));
            }
            boolean walking = !mob.kind.flies() && mob.walkAnimation.speed() > 0.08F;
            return state.setAndContinue(RawAnimation.begin().thenLoop(walking ? "walk" : "idle"));
        });
        MobAttacks.of(kind).stream().map(MobAttack::animation).distinct()
                .forEach(name -> controller.triggerableAnim(name, RawAnimation.begin().thenPlay(name)));
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
