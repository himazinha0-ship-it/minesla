package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.TerrainBreaker;
import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.people.Person;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.network.ArcPayload;
import dev.minesla.rpg.registry.ModEffects;
import dev.minesla.rpg.stats.PlayerStats;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Gente que luta como o jogador: tem nível, um estilo e golpes anunciados por uma pose. Aventureiros, procurados e caçadores de
 * recompensa mudam só quem eles atacam. Nenhum deles é salvo como criatura.
 */
public abstract class Fighter extends Person implements Foes.Striker {
    /** O dano recebido de jogadores é dividido por 1 + isto vezes o nível, de 0 a 1, e mais um tanto no fim ({@link #LATE_TOUGHNESS}). */
    private static final float TOUGHNESS_AT_MAX_LEVEL = 4;
    /** Quanto mais o dano é dividido perto do nível máximo, onde os jogadores têm bons artefatos, como nos bosses. Até o nível 150, quase nada. */
    private static final float LATE_TOUGHNESS = 22;
    private static final double LATE_CURVE = 6;
    private static final int HEALTH = 40;
    private static final float HEALTH_PER_LEVEL = 2;
    private static final int DAMAGE = 5;
    private static final float DAMAGE_PER_LEVEL = 0.06F;

    /** Parte da vida que uma poção devolve. */
    private static final float POTION = 0.35F;
    /** Um golpe acima desta parte da vida interrompe quem está bebendo. */
    private static final float SPILL = 0.03F;

    private final Map<FightMove, Integer> readyAt = new HashMap<>();
    private List<FightMove> moves = List.of();
    private Style style = Style.WARRIOR;
    private int fighterLevel = 1;
    private @Nullable FightMove move;
    private int moveAge;
    private int pause = 10;
    private int guardTicks;
    private final Wits wits = new Wits(this);
    /** O que estava na mão esquerda antes de pegar uma poção. */
    private ItemStack offhand = ItemStack.EMPTY;
    private int drinkAt;

    protected Fighter(EntityType<? extends Fighter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.ATTACK_DAMAGE, DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
    }

    /** Define quem é: nível, estilo, arma e um golpe só dele, se tiver. */
    protected void train(int level, Style style, ItemStack weapon, @Nullable FightMove signature) {
        fighterLevel = level;
        this.style = style;
        moves = signature == null ? style.moves() : java.util.stream.Stream.concat(style.moves().stream(), java.util.stream.Stream.of(signature)).toList();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH + level * HEALTH_PER_LEVEL);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE + level * DAMAGE_PER_LEVEL);
        setHealth(getMaxHealth());
        setItemSlot(EquipmentSlot.MAINHAND, weapon);
        setDropChance(EquipmentSlot.MAINHAND, 0);
        if (style == Style.GUARDIAN) {
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            setDropChance(EquipmentSlot.OFFHAND, 0);
        }
        setPersistenceRequired();
    }

    public int fighterLevel() {
        return fighterLevel;
    }

    public Style style() {
        return style;
    }

    /** O golpe em andamento, ou {@code null}. */
    public @Nullable FightMove move() {
        return move;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /** Quem está pronto para apanhar dele. */
    public abstract boolean isFoe(LivingEntity target);

    /** Quem um golpe de cura alcança. */
    boolean isFriend(LivingEntity other) {
        return other == this;
    }

    /** Quanto o dano de jogadores é dividido no nível máximo, além de 1 e de {@link #LATE_TOUGHNESS}. */
    protected float toughness() {
        return TOUGHNESS_AT_MAX_LEVEL;
    }

    /** De 0 a 1, quanto prefere avançar a estudar o adversário. */
    protected float boldness() {
        return 0.7F;
    }

    /** Se ainda tem uma poção e pode usá-la agora. */
    boolean canDrink() {
        return tickCount >= drinkAt && potions() > 0;
    }

    protected int potions() {
        return 0;
    }

    protected void usePotion() {}

    Wits wits() {
        return wits;
    }

    /** Escolhe um alvo novo, ou {@code null} para voltar ao que estava fazendo. */
    protected abstract @Nullable LivingEntity seek();

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (guardTicks > 0 && --guardTicks == 0) {
            setGesture(Gesture.NONE);
        }
        LivingEntity target = getTarget();
        if (target != null && (!target.isAlive() || !isFoe(target) || distanceToSqr(target) > 44 * 44)) {
            target = null;
        }
        if (target == null && tickCount % 10 == 0) {
            target = seek();
        }
        setTarget(target);
        if (target == null) {
            stopMove();
            wits.rest();
            return;
        }
        wits.tick(target);
        FightMove current = move;
        if (current != null) {
            getNavigation().stop();
            if (moveAge < current.hit()) {
                turnTo(target.position());
            }
            if (moveAge == current.hit()) {
                swing(InteractionHand.MAIN_HAND, true);
            }
            current.action().tick(this, target, moveAge);
            // O golpe pode ter acertado um parry, que o cancela no meio deste mesmo tick.
            if (move == current && ++moveAge >= current.length()) {
                stopMove();
                pause = Math.max(5, 18 - fighterLevel / 25) + random.nextInt(9);
            }
            return;
        }
        if (wits.stance() == Wits.Stance.WITHDRAW) {
            withdraw(target);
            return;
        }
        approach(target);
        if (--pause <= 0 && (wits.stance() == Wits.Stance.PRESS || style.range > 5)) {
            choose(target);
        }
    }

    private void choose(LivingEntity target) {
        double distance = Math.max(0, distanceTo(target) - target.getBbWidth() / 2);
        List<FightMove> options = moves.stream().filter(option -> distance >= option.min() && distance <= option.max()
                && readyAt.getOrDefault(option, 0) <= tickCount).toList();
        if (options.isEmpty() || !hasLineOfSight(target)) {
            pause = 4;
            return;
        }
        begin(options.get(random.nextInt(options.size())));
    }

    /** Começa um golpe. Público para os testes e para as demonstrações. */
    public void begin(FightMove chosen) {
        move = chosen;
        moveAge = 0;
        readyAt.put(chosen, tickCount + chosen.length() + chosen.cooldown());
        setGesture(chosen.pose());
        wits.spend(chosen);
        if (chosen == Moves.DRINK) {
            offhand = getOffhandItem();
            setItemSlot(EquipmentSlot.OFFHAND, PotionContents.createItemStack(Items.POTION, Potions.STRONG_HEALING));
            setDropChance(EquipmentSlot.OFFHAND, 0);
        }
    }

    /** O fim de uma poção bebida até a última gota. */
    void drunk() {
        usePotion();
        drinkAt = tickCount + 200;
        heal(getMaxHealth() * POTION);
        particles(ParticleTypes.HEART, position().add(0, 2, 0), 5, 0.4, 0.02);
    }

    /** Pula para aquele tick do golpe, quando ele já acertou o que tinha de acertar. */
    void stopAt(int age) {
        moveAge = Math.max(moveAge, age);
    }

    private void stopMove() {
        if (move != null) {
            if (move == Moves.DRINK) {
                setItemSlot(EquipmentSlot.OFFHAND, offhand);
                offhand = ItemStack.EMPTY;
            }
            move = null;
            if (guardTicks == 0) {
                setGesture(Gesture.NONE);
            }
        }
    }

    /** Corre para longe e bebe assim que tiver espaço. */
    private void withdraw(LivingEntity target) {
        if (canDrink() && (distanceTo(target) > 7 || !hasLineOfSight(target) || wits.isCornered())) {
            getNavigation().stop();
            begin(Moves.DRINK);
        } else if (tickCount % 8 == 0 || getNavigation().isDone()) {
            run(position().subtract(target.position()), 1.4);
        }
    }

    /** Corre naquela direção, desviando do que não dá para atravessar. */
    void run(Vec3 way, double speed) {
        Vec3 flat = way.multiply(1, 0, 1).normalize();
        for (int turn : new int[] {0, 35, -35, 75, -75}) {
            Vec3 to = position().add(flat.yRot((float) Math.toRadians(turn)).scale(11));
            BlockPos ground = Adventures.ground((ServerLevel) level(), to.x, to.z);
            if (Math.abs(ground.getY() - getY()) < 6 && getNavigation().moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, speed)) {
                return;
            }
        }
    }

    private void approach(LivingEntity target) {
        turnTo(target.position());
        double distance = distanceTo(target);
        if (wits.stance() == Wits.Stance.MEASURE && style.range <= 5 && distance < 8 && hasLineOfSight(target)) {
            getNavigation().stop();
            float side = (tickCount / 40 + getId()) % 2 == 0 ? 0.5F : -0.5F;
            getMoveControl().strafe(distance < 4.6 ? -0.7F : distance > 6.4 ? 0.4F : 0, side);
            return;
        }
        if (distance > style.range || !hasLineOfSight(target)) {
            if (tickCount % 5 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(target, 1.15);
            }
            return;
        }
        getNavigation().stop();
        if (style.range > 5 && distance < style.range - 4) {
            getMoveControl().strafe(-0.7F, 0.2F);
        } else {
            // Anda em volta, mudando de lado de vez em quando.
            getMoveControl().strafe(0, (tickCount / 50 + getId()) % 2 == 0 ? 0.35F : -0.35F);
        }
    }

    private void turnTo(Vec3 point) {
        float wanted = (float) (Mth.atan2(point.z - getZ(), point.x - getX()) * Mth.RAD_TO_DEG) - 90;
        float yaw = Mth.approachDegrees(getYRot(), wanted, 20);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        getLookControl().setLookAt(point.x, point.y + 1.5, point.z);
    }

    Vec3 ahead() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    // Golpes

    private float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    void sweep(double reach, double degrees, float strength, double push) {
        trail(degrees > 300 ? 6 : 20, (float) (degrees / 2), (float) -degrees, (float) reach);
        double limit = Math.cos(Math.toRadians(degrees / 2));
        for (LivingEntity target : Foes.in(this, getBoundingBox().inflate(reach, 1.5, reach))) {
            Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
            if (way.length() - target.getBbWidth() / 2 <= reach + 0.3 && (way.length() < 1 || way.normalize().dot(ahead()) >= limit)) {
                hit(target, strength, push, 0.2);
            }
        }
    }

    /** Fere em volta de um ponto à frente. */
    void slam(double ahead, double radius, float strength) {
        Vec3 at = position().add(ahead().scale(ahead));
        particles(ParticleTypes.EXPLOSION, at.add(0, 0.3, 0), 1, 0.2, 0);
        particles(ParticleTypes.POOF, at.add(0, 0.2, 0), 14, radius * 0.4, 0.05);
        sound(SoundEvents.MACE_SMASH_GROUND, 0.9F, 0.9F);
        for (LivingEntity target : Foes.in(this, AABB.ofSize(at, radius * 2, 3, radius * 2))) {
            if (target.position().subtract(at).horizontalDistance() <= radius + target.getBbWidth() / 2) {
                hit(target, strength, 0.6, 0.35);
            }
        }
    }

    void hit(LivingEntity target, float strength, double push, double up) {
        if (move != null && strike(this, target, power() * strength)) {
            SkillCast.pushAway(position(), target, push, up);
        }
    }

    @Override
    public boolean strike(Entity direct, LivingEntity target, float amount) {
        return target.hurt(direct == this ? damageSources().mobAttack(this) : new DamageSource(registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MagicService.SPELL_DAMAGE), direct, this), amount);
    }

    void dash(LivingEntity target, double speed, double up) {
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        setDeltaMovement(way.x * speed, up, way.z * speed);
        hasImpulse = true;
        sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.7F, 1.3F);
    }

    void backStep(LivingEntity target) {
        Vec3 way = position().subtract(target.position()).multiply(1, 0, 1).normalize();
        setDeltaMovement(way.x * 0.85, 0.36, way.z * 0.85);
        hasImpulse = true;
    }

    void hazard(Hazard.Kind kind, Vec3 at, int delay, float strength) {
        BlockPos below = TerrainBreaker.groundBelow(level(), at);
        Hazard.spawn(this, kind, below == null ? at : new Vec3(at.x, below.getY() + 1, at.z), delay, power() * strength);
    }

    /** @param turn desvio em graus, para os leques */
    BossShot shoot(BossShot.Kind kind, LivingEntity target, float turn, double speed, float strength) {
        Vec3 from = getEyePosition().add(ahead().scale(0.5)).add(0, -0.2, 0);
        Vec3 way = target.getBoundingBox().getCenter().subtract(from).yRot((float) Math.toRadians(turn));
        sound(SoundEvents.BLAZE_SHOOT, 0.6F, 1.4F);
        return BossShot.shoot(this, kind, from, way, speed, power() * strength);
    }

    void arrow(LivingEntity target, float turn, float strength) {
        Arrow arrow = new Arrow(level(), this, new ItemStack(Items.ARROW), getMainHandItem());
        Vec3 way = target.getEyePosition().add(0, -0.35, 0).subtract(arrow.position()).yRot((float) Math.toRadians(turn));
        arrow.shoot(way.x, way.y + way.horizontalDistance() * 0.06, way.z, 2.1F, 1.5F);
        // O jogo multiplica o dano da flecha pela velocidade.
        arrow.setBaseDamage(power() * strength / 2.1);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        sound(SoundEvents.ARROW_SHOOT, 0.9F, 1);
        level().addFreshEntity(arrow);
    }

    /** Some em fumaça e reaparece perto do alvo, atrás dele se houver lugar. */
    void blinkBehind(LivingEntity target, double away) {
        for (int i = 0; i < 10; i++) {
            float turn = (i % 2 == 0 ? 1 : -1) * i * 0.35F;
            Vec3 to = target.position().add(Vec3.directionFromRotation(0, target.getYRot()).yRot(turn).scale(-away)).add(0, 0.1, 0);
            boolean clear = level().clip(new ClipContext(target.getEyePosition(), to.add(0, 1, 0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
            if (clear && level().noCollision(this, getBoundingBox().move(to.subtract(position()))) && TerrainBreaker.groundBelow(level(), to) != null) {
                particles(ParticleTypes.LARGE_SMOKE, position().add(0, 1, 0), 24, 0.35, 0.03);
                teleportTo(to.x, to.y, to.z);
                particles(ParticleTypes.LARGE_SMOKE, position().add(0, 1, 0), 16, 0.35, 0.03);
                sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9F, 1.3F);
                turnTo(target.position());
                return;
            }
        }
    }

    /** Guarda alta: por um tempo, quase nada passa. */
    void raiseGuard(int ticks) {
        guardTicks = ticks;
        sound(SoundEvents.SHIELD_BLOCK, 0.8F, 0.8F);
    }

    /** Larga o golpe e a guarda. */
    protected void standDown() {
        guardTicks = 0;
        stopMove();
        setGesture(Gesture.NONE);
    }

    void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.NEUTRAL, volume, pitch);
    }

    private void trail(float tilt, float from, float sweep, float reach) {
        PacketDistributor.sendToPlayersTrackingEntity(this, new ArcPayload(getId(), tilt, from, sweep, reach * 0.4F, reach + 0.2F, style.color));
        sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1);
    }

    // Vida

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (source.is(DamageTypeTags.IS_FALL)) {
                return false;
            }
            if (source.getEntity() != null && wits.avoids(source)) {
                return false;
            }
            if (source.getEntity() instanceof Player) {
                float level = (float) fighterLevel / PlayerStats.MAX_LEVEL;
                amount /= 1 + toughness() * level + LATE_TOUGHNESS * (float) Math.pow(level, LATE_CURVE);
            }
            if (guardTicks > 0 && source.getEntity() != null) {
                amount *= 0.25F;
                sound(SoundEvents.SHIELD_BLOCK, 1, 1);
            }
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && move == Moves.DRINK && amount > getMaxHealth() * SPILL) {
            // Um golpe firme derruba o frasco. A poção não se perde, mas ele precisa de tempo para tentar de novo.
            stopMove();
            drinkAt = tickCount + 120;
            sound(SoundEvents.GLASS_BREAK, 0.7F, 1.3F);
        }
        return hurt;
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        boolean added = super.addEffect(effect, source);
        if (added && effect.is(ModEffects.STUNNED) && !level().isClientSide) {
            guardTicks = 0;
            stopMove();
            pause = 12;
        }
        return added;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }
}
