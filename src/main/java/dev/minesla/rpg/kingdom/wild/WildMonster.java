package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Hostil dos reinos. O dano e a resistência acompanham o nível do jogador, como nos mobs das dungeons. */
public final class WildMonster extends Monster implements Wild, Foes.Striker {
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(WildMonster.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(WildMonster.class, EntityDataSerializers.BOOLEAN);
    private static final double SIGHT = 24;
    /** Da Baleia Estelar, que precisa achar quem atirou nela de longe. */
    private static final double FAR_SIGHT = 48;
    /** Quem é territorial desiste a esta distância do lugar dele. */
    private static final int CHASE = 26;
    /** A Árvore Desperta leva este tempo para acordar e, sem inimigos, volta a dormir depois do segundo. */
    private static final int WAKING = 24;
    private static final int DROWSY = 80;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final WildKind kind;
    private final WildFight fight;
    private final @Nullable LavaSwim swim;
    private int waking;
    private int idle;

    public WildMonster(EntityType<? extends WildMonster> type, Level level, WildKind kind) {
        super(type, level);
        this.kind = kind;
        this.fight = new WildFight(this, kind);
        this.swim = kind.swimsInLava() ? new LavaSwim(this) : null;
        xpReward = kind.rare() ? 30 : kind == WildKind.CAVE_BEAR ? 10 : 6;
        if (kind.climbs()) {
            // Mesmo parada, esta navegação insiste no último destino, e a aranha morderia de costas para o alvo.
            navigation = new WallClimberNavigation(this, level) {
                @Override
                public void tick() {
                    LivingEntity target = getTarget();
                    if (!fight.isAttacking() && (target == null || fight.distanceTo(target) > WildFightGoal.CLOSE)) {
                        super.tick();
                    }
                }
            };
        } else if (kind.flies()) {
            navigation = new FlyingPathNavigation(this, level);
            moveControl = new FlyingMoveControl(this, 20, true);
            setNoGravity(true);
        }
        if (swim != null) {
            setPathfindingMalus(PathType.LAVA, 0);
        }
        if (sleeps()) {
            setHidden(true);
        }
        if (!level.isClientSide) {
            addGoals();
        }
    }

    private void addGoals() {
        boolean territorial = kind.temper() == WildKind.Temper.TERRITORIAL;
        if (swim == null) {
            goalSelector.addGoal(0, new FloatGoal(this));
        }
        goalSelector.addGoal(1, new WildFightGoal(this, fight, 1));
        if (territorial) {
            goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.8));
        }
        if (!sleeps()) {
            goalSelector.addGoal(3, swim != null ? swim.new Drift() : kind.drifts() ? new DriftGoal(this, 7, 16, 40, 0.16) : kind.flies() ? new WaterAvoidingRandomFlyingGoal(this, 1) : new WaterAvoidingRandomStrollGoal(this, 0.7));
            goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
            goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        }
        HurtByTargetGoal revenge = new HurtByTargetGoal(this);
        // A matilha inteira responde por um.
        targetSelector.addGoal(1, kind.hunts() ? revenge.setAlertOthers() : revenge);
        if (kind.temper() == WildKind.Temper.NEUTRAL) {
            return;
        }
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> !territorial || distanceTo(target) < kind.territory()));
    }

    public static AttributeSupplier.Builder attributes(WildKind kind) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.MOVEMENT_SPEED, kind.speed).add(Attributes.FOLLOW_RANGE, kind == WildKind.STAR_WHALE ? FAR_SIGHT : SIGHT).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FLYING_SPEED, 0.8)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.health >= 100 ? 0.9 : kind.health >= 40 ? 0.6 : 0.1);
    }

    @Override
    public WildKind kind() {
        return kind;
    }

    @Override
    public WildFight fight() {
        return fight;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLIMBING, false);
        builder.define(HIDDEN, false);
    }

    @Nullable LavaSwim swim() {
        return swim;
    }

    // A serpente se move por conta própria na lava, que para os outros é um freio.

    @Override
    protected boolean isAffectedByFluids() {
        return swim == null && super.isAffectedByFluids();
    }

    @Override
    public boolean isPushedByFluid() {
        return swim == null && super.isPushedByFluid();
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return swim == null ? super.checkSpawnObstruction(level) : level.isUnobstructed(this);
    }

    /** Os outros monstros evitam lugares claros, e a lava é um deles. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return swim == null ? super.getWalkTargetValue(pos, level) : 0;
    }

    private boolean sleeps() {
        return kind == WildKind.AWAKENED_TREE;
    }

    @Override
    public boolean isHidden() {
        return entityData.get(HIDDEN);
    }

    void setHidden(boolean hidden) {
        entityData.set(HIDDEN, hidden);
    }

    /** Acordando, ela ainda não anda nem bate. */
    @Override
    protected boolean isImmobile() {
        return waking > 0 || super.isImmobile();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && kind.climbs()) {
            entityData.set(CLIMBING, horizontalCollision);
        }
        if (!level().isClientSide && kind.flies()) {
            // Atordoado ou morto, despenca; quem vive sobre o vazio, só se houver chão embaixo.
            setNoGravity(isAlive() && !hasEffect(ModEffects.STUNNED) || kind.drifts() && !Sky.isOverLand(this));
        }
        if (!level().isClientSide && kind.drifts()) {
            Sky.keepAloft(this);
        }
        if (!level().isClientSide && swim != null) {
            swim.tick();
        }
        if (waking > 0) {
            waking--;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (sleeps()) {
            doze();
        } else if (isHidden() && !fight.isAttacking()) {
            // O sumiço foi interrompido por um parry ou atordoamento.
            setHidden(false);
        }
        if (kind.temper() == WildKind.Temper.TERRITORIAL) {
            if (!hasRestriction()) {
                restrictTo(blockPosition(), (int) kind.territory());
            }
            LivingEntity target = getTarget();
            if (target != null && getRestrictCenter().distSqr(blockPosition()) > CHASE * CHASE) {
                setTarget(null);
                setLastHurtByMob(null);
            }
        }
    }

    private void doze() {
        if (getTarget() == null) {
            if (!isHidden() && getNavigation().isDone() && ++idle > DROWSY) {
                setHidden(true);
            }
            return;
        }
        idle = 0;
        if (isHidden()) {
            setHidden(false);
            if (!fight.isAttacking()) {
                waking = WAKING;
                triggerAnim("main", "wake");
                fight.sound(SoundEvents.CHERRY_WOOD_BREAK, 1.5F, 0.4F);
            }
        }
    }

    @Override
    public boolean onClimbable() {
        return kind.climbs() ? entityData.get(CLIMBING) : super.onClimbable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !kind.flies() && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return kind.hunts() ? 5 : super.getMaxSpawnClusterSize();
    }

    /** O que cairia no vazio ou na lava vai para quem a venceu. */
    @Override
    public @Nullable ItemEntity spawnAtLocation(ItemStack stack, float offset) {
        ItemEntity item = super.spawnAtLocation(stack, offset);
        if (item != null && kind.drifts() && lastHurtByPlayer != null && !Sky.isOverLand(this)) {
            item.setPos(lastHurtByPlayer.position());
            item.setDeltaMovement(Vec3.ZERO);
        } else if (item != null && swim != null && isInLava() && getKillCredit() instanceof LivingEntity winner) {
            // O que a serpente solta queimaria na lava.
            item.moveTo(winner.position());
        }
        return item;
    }

    /** A baleia e a cauda da serpente vão muito além da caixa de colisão. */
    @Override
    public AABB getBoundingBoxForCulling() {
        if (swim != null) {
            return getBoundingBox().inflate(4, 1.5, 4);
        }
        return kind == WildKind.STAR_WHALE ? super.getBoundingBoxForCulling().inflate(4) : super.getBoundingBoxForCulling();
    }

    @Override
    protected float getSoundVolume() {
        return kind == WildKind.STAR_WHALE ? 3 : super.getSoundVolume();
    }

    @Override
    public boolean strike(Entity direct, LivingEntity target, float amount) {
        return fight.strike(direct, target, amount);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (kind.isCharged() && source.is(DamageTypeTags.IS_LIGHTNING)) {
            return false;
        }
        boolean absolute = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return super.hurt(source, absolute ? amount : WildFight.soften(source, amount));
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        boolean added = super.addEffect(effect, source);
        if (added && effect.is(ModEffects.STUNNED) && !level().isClientSide) {
            fight.cancel();
        }
        return added;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            fight.cancel();
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isHidden() ? null : kind.voice.ambient;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind.voice.hurt;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind.voice.death;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * kind.pitch;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        Wild.addController(this, controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
