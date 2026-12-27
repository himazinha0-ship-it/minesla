package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.network.BeamPayload;
import dev.minesla.rpg.registry.ModEffects;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Os golpes de um bicho em andamento, no servidor. Quem persegue e chama {@link #tick} é o {@link WildFightGoal}. */
public final class WildFight {
    /** Um jogador no nível máximo recebe o triplo e causa um quarto, como nos mobs das dungeons. */
    private static final float DAMAGE_AT_MAX_LEVEL = 2;
    private static final float TOUGHNESS_AT_MAX_LEVEL = 3;
    /** Ticks além do ponto em que o frio começa a ferir. Ele passa ao dobro da velocidade. */
    private static final int CHILL = 90;
    private static final int TRAPPED_TICKS = 30;
    private static final int DIZZY_TICKS = 30;
    /** A de um creeper comum é 3. */
    private static final float BURST_POWER = 2;
    private static final ExplosionDamageCalculator BLOCKS_ONLY = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return false;
        }

        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return 0;
        }
    };

    private final Mob mob;
    private final WildKind kind;
    private final Map<WildAttack, Integer> readyAt = new HashMap<>();
    /** Quem já foi atingido pelo salto ou pela investida em andamento. */
    private final Set<Entity> rammed = new HashSet<>();
    private @Nullable WildAttack attack;
    private int age;
    /** Ponto marcado pelo golpe em andamento. */
    private @Nullable Vec3 aimed;
    private int pause = 10;

    WildFight(Mob mob, WildKind kind) {
        this.mob = mob;
        this.kind = kind;
    }

    public Mob body() {
        return mob;
    }

    public boolean isAttacking() {
        return attack != null;
    }

    /** Começa um golpe. Público para os testes e para as cenas de demonstração. */
    public void begin(WildAttack chosen) {
        attack = chosen;
        age = 0;
        aimed = null;
        rammed.clear();
        readyAt.put(chosen, mob.tickCount + chosen.length() + chosen.cooldown());
        ((Wild) mob).triggerAnim("main", chosen.animation());
    }

    /** Adia um golpe, para o bando não usar todos o mesmo de uma vez. */
    void delay(WildAttack attack, int ticks) {
        readyAt.merge(attack, mob.tickCount + ticks, Math::max);
    }

    /** Um parry, um atordoamento ou a morte interrompem o golpe. */
    void cancel() {
        if (attack != null) {
            attack = null;
            ((Wild) mob).stopTriggeredAnim("main", null);
        }
        pause = 10;
    }

    void tick(LivingEntity target) {
        WildAttack current = attack;
        if (current == null) {
            if (--pause <= 0) {
                choose(target);
            }
            return;
        }
        mob.getNavigation().stop();
        if (age < current.lock()) {
            turnTo(target.position());
        }
        current.action().tick(this, target, age);
        // O golpe pode ter acertado um parry, que o cancela no meio deste mesmo tick.
        if (attack == current && ++age >= current.length()) {
            attack = null;
            pause = 6 + mob.getRandom().nextInt(12);
        }
    }

    private void choose(LivingEntity target) {
        double distance = distanceTo(target);
        List<WildAttack> options = WildAttacks.of(kind).stream().filter(option -> distance >= option.min() && distance <= option.max()
                && readyAt.getOrDefault(option, 0) <= mob.tickCount).toList();
        if (options.isEmpty() || !mob.hasLineOfSight(target)) {
            pause = 4;
            return;
        }
        begin(options.get(mob.getRandom().nextInt(options.size())));
    }

    /** Da borda do corpo até o alvo. */
    double distanceTo(LivingEntity target) {
        return Math.max(0, mob.distanceTo(target) - mob.getBbWidth() / 2);
    }

    void turnTo(Vec3 point) {
        float wanted = (float) Math.toDegrees(Mth.atan2(point.z - mob.getZ(), point.x - mob.getX())) - 90;
        float yaw = Mth.approachDegrees(mob.getYRot(), wanted, 16);
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
    }

    private Vec3 forward() {
        return Vec3.directionFromRotation(0, mob.getYRot());
    }

    // Golpes

    /** Só o alvo e jogadores: um urso não derruba os bichos em volta. */
    List<LivingEntity> victims(AABB area) {
        LivingEntity target = mob.getTarget();
        return mob.level().getEntitiesOfClass(LivingEntity.class, area, entity -> entity != mob && entity.isAlive()
                && (entity == target || entity instanceof Player player && player.canBeSeenAsEnemy() && !kind.temper().isAnimal()));
    }

    void sweep(double range, double degrees, float strength, double push) {
        double limit = Math.cos(Math.toRadians(degrees / 2));
        double reach = range + mob.getBbWidth() / 2 + 0.3;
        for (LivingEntity target : victims(mob.getBoundingBox().inflate(reach, 1.5, reach))) {
            Vec3 way = target.position().subtract(mob.position()).multiply(1, 0, 1);
            if (way.length() - target.getBbWidth() / 2 <= reach && (way.length() < 1 || way.normalize().dot(forward()) >= limit)) {
                hit(target, strength, push, 0.2);
            }
        }
    }

    /** Fere em volta de um ponto à frente. */
    void slam(double ahead, double radius, float strength) {
        slam(ahead, radius, strength, ParticleTypes.SNOWFLAKE);
    }

    void slam(double ahead, double radius, float strength, ParticleOptions dust) {
        Vec3 at = mob.position().add(forward().scale(ahead));
        particles(ParticleTypes.EXPLOSION, at.add(0, 0.3, 0), 1, 0.2);
        particles(kind.isCharged() ? ParticleTypes.ELECTRIC_SPARK : dust, at.add(0, 0.4, 0), 40, radius / 2);
        for (LivingEntity target : victims(AABB.ofSize(at, radius * 2, 4, radius * 2))) {
            if (target.position().subtract(at).horizontalDistance() <= radius + target.getBbWidth() / 2) {
                hit(target, strength, 0.6, 0.45);
            }
        }
    }

    /** Fere todos em volta, menos quem está atrás de uma parede. */
    void burst(double radius, float strength, double push) {
        for (LivingEntity target : victims(mob.getBoundingBox().inflate(radius, 3, radius))) {
            if (distanceTo(target) <= radius && mob.hasLineOfSight(target)) {
                hit(target, strength, push, 0.35);
            }
        }
    }

    void leapAt(LivingEntity target) {
        Vec3 way = target.position().subtract(mob.position());
        mob.setDeltaMovement(way.x * 0.17, 0.38 + Math.max(0, way.y) * 0.1, way.z * 0.17);
        mob.hasImpulse = true;
        sound(SoundEvents.GOAT_LONG_JUMP, 0.7F, 1.2F);
    }

    void rush(double speed) {
        Vec3 way = forward().scale(speed);
        mob.setDeltaMovement(way.x, mob.getDeltaMovement().y, way.z);
    }

    /** Fere quem encostar no corpo, uma vez por golpe. */
    void ram(float strength, double push) {
        for (LivingEntity target : victims(mob.getBoundingBox().inflate(0.45))) {
            if (attack != null && rammed.add(target)) {
                hit(target, strength, push, 0.3);
            }
        }
    }

    void shoot(BossShot.Kind shot, LivingEntity target, double speed, float strength) {
        Vec3 from = mob.getEyePosition().add(forward().scale(mob.getBbWidth() / 2 + 0.3));
        sound(shot == BossShot.Kind.SPARK_ARROW ? SoundEvents.SKELETON_SHOOT : SoundEvents.SNOWBALL_THROW, 1, shot == BossShot.Kind.SPARK_ARROW ? 1.2F : 0.6F);
        BossShot.shoot(mob, shot, from, target.getBoundingBox().getCenter().subtract(from), speed, power() * strength);
    }

    // Trovália

    /** Rodeia o alvo pelo alto. */
    void circle(LivingEntity target) {
        Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? forward().reverse() : away.normalize();
        if (kind == WildKind.ASH_BAT) {
            // Baixo o bastante para uma espada alcançar.
            fly(target.position().add(away.yRot(0.9F).scale(2.6)).add(0, 1.9 + Math.sin(mob.tickCount * 0.25 + mob.getId()) * 0.6, 0));
            turnTo(target.position());
            return;
        }
        // Um corpo grande precisa de mais espaço, senão o próprio voo esbarraria no alvo.
        double room = 5 + mob.getBbWidth() * (kind.drifts() ? 0.8 : 0);
        fly(target.position().add(away.yRot(0.5F).scale(room)).add(0, 5 + Math.sin(mob.tickCount * 0.08) * 0.5, 0));
        turnTo(target.position());
    }

    void fly(Vec3 goal) {
        Vec3 way = goal.subtract(mob.position());
        double speed = mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
        mob.setDeltaMovement(mob.getDeltaMovement().lerp(way.length() > 1 ? way.normalize().scale(speed) : way.scale(speed), 0.2));
    }

    /** Dispara em linha reta para o meio do alvo. */
    void diveAt(LivingEntity target) {
        mob.setDeltaMovement(target.getBoundingBox().getCenter().subtract(mob.getBoundingBox().getCenter()).normalize().scale(1.15));
        mob.hasImpulse = true;
    }

    /** Uma descarga que salta do corpo para quem o tocou. */
    void shock(LivingEntity target, float strength) {
        beam(mob.getBoundingBox().getCenter(), target.getBoundingBox().getCenter(), BeamPayload.BOLT);
        particles(ParticleTypes.ELECTRIC_SPARK, target.getBoundingBox().getCenter(), 12, 0.3);
        sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.3F, 1.8F);
        hit(target, strength, 0.4, 0.2);
    }

    /** Quem corre contra uma parede fica tonto. */
    void crashIntoWalls() {
        if (mob.horizontalCollision) {
            sound(SoundEvents.SHIELD_BLOCK, 1, 0.6F);
            mob.addEffect(new MobEffectInstance(ModEffects.STUNNED, DIZZY_TICKS, 0, false, false));
        }
    }

    /** Raio reto na direção do corpo. Quem saiu da linha depois que ele parou de girar escapa. */
    void bolt(LivingEntity target, double range, float strength) {
        Vec3 from = mob.getEyePosition().add(forward().scale(mob.getBbWidth() / 2)).add(0, -0.6, 0);
        Vec3 way = target.getBoundingBox().getCenter().subtract(from);
        double ahead = way.dot(forward());
        double aside = way.subtract(forward().scale(ahead)).horizontalDistance();
        boolean hits = ahead > 0 && ahead <= range && aside <= 0.7 + target.getBbWidth() / 2 && mob.hasLineOfSight(target);
        Vec3 far = from.add(forward().scale(range)).add(0, way.y * range / Math.max(1, ahead), 0);
        Vec3 end = hits ? target.getBoundingBox().getCenter() : mob.level().clip(new ClipContext(from, far, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, mob)).getLocation();
        beam(from, end, BeamPayload.BOLT);
        particles(ParticleTypes.ELECTRIC_SPARK, end, 24, 0.4);
        sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.4F, 1.6F);
        if (hits) {
            hit(target, strength, 0.5, 0.25);
        }
    }

    /**
     * O fim do creeper: um raio que fere em volta e uma explosão menor que a de um creeper comum, que só quebra blocos.
     * Aparado, ele não explode.
     */
    void burst(double radius) {
        Vec3 at = mob.position();
        beam(at.add(0, 12, 0), at, BeamPayload.STRIKE);
        for (LivingEntity target : victims(mob.getBoundingBox().inflate(radius))) {
            double distance = distanceTo(target);
            if (distance < radius && mob.hasLineOfSight(target)) {
                hit(target, (float) (1 - 0.7 * distance / radius), 0.9, 0.4);
            }
        }
        if (attack == null) {
            return;
        }
        particles(ParticleTypes.ELECTRIC_SPARK, at.add(0, 0.8, 0), 60, 1.2);
        sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2F, 1);
        mob.level().explode(mob, null, BLOCKS_ONLY, at.x, at.y, at.z, BURST_POWER, false, Level.ExplosionInteraction.MOB);
        mob.discard();
    }

    void beam(Vec3 from, Vec3 to, int style) {
        PacketDistributor.sendToPlayersTrackingEntity(mob, new BeamPayload(from, to, School.LIGHTNING, style));
    }

    void aim(Vec3 point) {
        aimed = point;
    }

    @Nullable Vec3 aimed() {
        return aimed;
    }

    /** Some ou volta a aparecer; quem não sabe se esconder ignora. */
    void hide(boolean hidden) {
        if (mob instanceof WildMonster monster) {
            monster.setHidden(hidden);
        }
    }

    /** Dano que não vem do corpo dele: nem parry nem roll seguram, é preciso sair do lugar. */
    boolean hitFromAfar(LivingEntity target, float strength) {
        return strike(mob, target, power() * strength, new DamageSource(mob.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(MagicService.SPELL_DAMAGE), mob.position()));
    }

    /** Para onde ele anda entre um golpe e outro; {@code null} é ficar onde está. */
    @Nullable Vec3 approach(LivingEntity target) {
        double distance = distanceTo(target);
        if (kind == WildKind.MARSH_WITCH && distance < 8 && distance > 3 && mob.hasLineOfSight(target)) {
            return null;
        }
        if (kind == WildKind.NIGHT_PANTHER && distance > 3) {
            // Dá a volta pelo lado e chega pelas costas.
            Vec3 facing = Vec3.directionFromRotation(0, target.getYRot());
            Vec3 way = mob.position().subtract(target.position()).multiply(1, 0, 1).normalize();
            if (way.dot(facing) < 0.2) {
                return target.position().subtract(facing.scale(3));
            }
            Vec3 side = new Vec3(-facing.z, 0, facing.x);
            return target.position().add(side.scale(way.dot(side) < 0 ? -6 : 6));
        }
        return target.position();
    }

    float power() {
        return (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private void hit(LivingEntity target, float strength, double push, double up) {
        if (strike(mob, target, power() * strength)) {
            SkillCast.pushAway(mob.position(), target, push, up);
        }
    }

    /** @param direct o que encostou no alvo; o próprio bicho, em um golpe corpo a corpo */
    boolean strike(Entity direct, LivingEntity target, float amount) {
        return strike(direct, target, amount, direct == mob ? mob.damageSources().mobAttack(mob)
                : new DamageSource(mob.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(MagicService.SPELL_DAMAGE), direct, mob));
    }

    private boolean strike(Entity direct, LivingEntity target, float amount, DamageSource source) {
        float scaled = target instanceof Player player ? amount * (1 + DAMAGE_AT_MAX_LEVEL * Foes.levelOf(player)) : amount;
        boolean hurt = target.hurt(source, scaled);
        if (hurt) {
            afflict(direct, target);
        }
        return hurt;
    }

    /** O dano de um jogador contra ele, ajustado ao nível. */
    static float soften(DamageSource source, float amount) {
        return source.getEntity() instanceof Player player ? amount / (1 + TOUGHNESS_AT_MAX_LEVEL * Foes.levelOf(player)) : amount;
    }

    private void afflict(Entity direct, LivingEntity target) {
        if (attack != null) {
            SolariaAttacks.afflict(kind, attack, target);
            EstelariaAttacks.afflict(kind, attack, target);
            CindariaAttacks.afflict(kind, attack, target);
        }
        if (kind == WildKind.FROZEN_ZOMBIE) {
            chill(target);
        } else if (kind == WildKind.ICE_SPIDER && direct != mob) {
            // Preso no gelo: não anda, mas ainda pode rolar, aparar e bater.
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TRAPPED_TICKS, 6, false, false, true));
            chill(target);
            particles(ParticleTypes.SNOWFLAKE, target.getBoundingBox().getCenter(), 40, 0.4);
            sound(SoundEvents.PLAYER_HURT_FREEZE, 1, 0.8F);
        }
    }

    private static void chill(LivingEntity target) {
        if (target.canFreeze()) {
            target.setTicksFrozen(target.getTicksRequiredToFreeze() + CHILL);
        }
    }

    void particles(ParticleOptions particle, Vec3 at, int count, double spread) {
        ((ServerLevel) mob.level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.03);
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), sound, mob.getSoundSource(), volume, pitch);
    }
}
