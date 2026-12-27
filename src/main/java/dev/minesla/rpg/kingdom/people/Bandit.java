package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.kingdom.border.Soldier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Bandido dos acampamentos. A força acompanha o nível do jogador, como nos mobs das dungeons. */
public final class Bandit extends Person implements Enemy {
    private static final float DAMAGE_AT_MAX_LEVEL = 2;
    private static final float TOUGHNESS_AT_MAX_LEVEL = 3;
    private static final Item[] WEAPONS = {Items.IRON_SWORD, Items.IRON_AXE, Items.STONE_SWORD, Items.IRON_SWORD};

    public Bandit(EntityType<? extends Bandit> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.ARMOR, 6);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10));
        targetSelector.addGoal(0, new HurtByTargetGoal(this, Bandit.class).setAlertOthers());
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Soldier.class, true));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group) {
        RandomSource random = level.getRandom();
        setSkin("bandit_" + random.nextInt(4));
        setItemSlot(EquipmentSlot.MAINHAND, WEAPONS[random.nextInt(WEAPONS.length)].getDefaultInstance());
        setDropChance(EquipmentSlot.MAINHAND, 0.03F);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, source.getEntity() instanceof Player player ? amount / (1 + TOUGHNESS_AT_MAX_LEVEL * Foes.levelOf(player)) : amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        swing(InteractionHand.MAIN_HAND);
        return target.hurt(damageSources().mobAttack(this),
                target instanceof Player player ? damage * (1 + DAMAGE_AT_MAX_LEVEL * Foes.levelOf(player)) : damage);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }
}
