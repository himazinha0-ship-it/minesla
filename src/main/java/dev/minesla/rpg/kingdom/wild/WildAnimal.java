package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Animal dos reinos: pasta, se reproduz e foge ou revida, conforme o {@link WildKind}. */
public final class WildAnimal extends Animal implements Wild {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final WildKind kind;
    private final WildFight fight;

    public WildAnimal(EntityType<? extends WildAnimal> type, Level level, WildKind kind) {
        super(type, level);
        this.kind = kind;
        this.fight = new WildFight(this, kind);
        if (swims()) {
            setPathfindingMalus(PathType.WATER, 0);
        }
        if (!level.isClientSide) {
            addGoals();
        }
    }

    /** Fora de {@code registerGoals}, que o jogo chama antes de {@code kind} existir. */
    private void addGoals() {
        boolean fightsBack = kind.temper() == WildKind.Temper.DEFENSIVE;
        goalSelector.addGoal(0, new FloatGoal(this));
        if (fightsBack) {
            goalSelector.addGoal(1, new WildFightGoal(this, fight, 1.6));
            targetSelector.addGoal(1, new HurtByTargetGoal(this) {
                @Override
                public boolean canUse() {
                    return !isBaby() && super.canUse();
                }
            });
        }
        goalSelector.addGoal(1, new PanicGoal(this, 1.7) {
            @Override
            public boolean canUse() {
                return (!fightsBack || isBaby()) && super.canUse();
            }
        });
        goalSelector.addGoal(2, new BreedGoal(this, 1));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, swims() ? new RandomStrollGoal(this, 1, 80) : new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.Builder attributes(WildKind kind) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.MOVEMENT_SPEED, kind.speed).add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, kind == WildKind.PENGUIN ? 1 : 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.health >= 30 ? 0.5 : 0);
    }

    private boolean swims() {
        return kind == WildKind.PENGUIN;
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
    public boolean isFood(ItemStack stack) {
        return stack.is(kind.food);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return (AgeableMob) getType().create(level);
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
    protected SoundEvent getAmbientSound() {
        return kind.voice.ambient;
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
