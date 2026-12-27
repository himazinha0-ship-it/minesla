package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.registry.ModEffects;
import dev.minesla.rpg.stats.PlayerStats;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * A cabeça de quem luta. Cada golpe gasta fôlego; sem ele, a pessoa se afasta e estuda o adversário em vez de avançar. Também decide
 * quando recuar para beber uma poção, quando aproveitar um descuido e quando desviar. Contra bichos comuns, só ataca.
 */
final class Wits {
    enum Stance {
        /** Parte para cima. */
        PRESS,
        /** Fica fora do alcance, andando em volta. */
        MEASURE,
        /** Abre distância para se curar. */
        WITHDRAW
    }

    private static final float BREATH = 100;
    private static final float TIRED = 30;
    private static final float DODGE_COST = 25;
    /** Vida em que vale a pena parar para beber. */
    private static final float HURTING = 0.45F;
    /** Ninguém reage a um ataque de surpresa. */
    private static final int ALERT_TICKS = 10;

    private final Fighter self;
    private Stance stance = Stance.PRESS;
    private float breath = BREATH;
    private int until;
    private int engaged;
    private int dodgeAt;
    private int safeUntil;

    Wits(Fighter self) {
        this.self = self;
    }

    Stance stance() {
        return stance;
    }

    private float skill() {
        return (float) self.fighterLevel() / PlayerStats.MAX_LEVEL;
    }

    /** O recuo está acabando sem que tenha aberto distância. */
    boolean isCornered() {
        return stance == Stance.WITHDRAW && until - self.tickCount < 10;
    }

    void rest() {
        engaged = 0;
        until = 0;
        stance = Stance.PRESS;
        breath = Math.min(BREATH, breath + 1);
    }

    void spend(FightMove move) {
        breath = Math.max(0, breath - 8 - move.length() * 0.45F);
    }

    private void take(Stance next, int ticks) {
        stance = next;
        until = self.tickCount + ticks;
    }

    void tick(LivingEntity target) {
        engaged++;
        breath = Math.min(BREATH, breath + (stance == Stance.PRESS ? 0.4F : 1));
        if (!isWorthy(target)) {
            stance = Stance.PRESS;
            return;
        }
        if (self.tickCount >= until || stance == Stance.MEASURE && self.tickCount % 5 == 0 && breath > TIRED && isOpen(target)
                && self.getRandom().nextFloat() < 0.3F + skill() * 0.6F) {
            think(target);
        }
        if (self.tickCount % 2 == 0 && self.move() == null) {
            dodgeShots();
        }
    }

    private void think(LivingEntity target) {
        var random = self.getRandom();
        if (self.getHealth() < self.getMaxHealth() * HURTING && self.canDrink() && stance != Stance.WITHDRAW) {
            take(Stance.WITHDRAW, 50);
        } else if (breath < TIRED) {
            take(Stance.MEASURE, 45 + random.nextInt(30));
        } else if (isOpen(target)) {
            take(Stance.PRESS, 40);
        } else if (target.isBlocking()) {
            take(Stance.MEASURE, 25);
        } else if (stance == Stance.PRESS && random.nextFloat() > self.boldness()) {
            take(Stance.MEASURE, 30 + random.nextInt(30));
        } else {
            take(Stance.PRESS, 50 + random.nextInt(40));
        }
    }

    /** Jogadores e gente treinada merecem cuidado. */
    private static boolean isWorthy(LivingEntity target) {
        return target instanceof Player || target instanceof Fighter;
    }

    /** Um descuido: comendo, atordoado ou quase caindo. */
    private static boolean isOpen(LivingEntity target) {
        return target.isUsingItem() && !target.isBlocking() || target.hasEffect(ModEffects.STUNNED) || target.getHealth() < target.getMaxHealth() * 0.25F;
    }

    private boolean isReady() {
        return self.tickCount >= dodgeAt && breath >= DODGE_COST && !self.hasEffect(ModEffects.STUNNED);
    }

    private void tire() {
        breath -= DODGE_COST;
        dodgeAt = self.tickCount + 75 - (int) (skill() * 35);
    }

    /** Sai da linha de um disparo que vem na direção dele. */
    private void dodgeShots() {
        if (!isReady()) {
            return;
        }
        for (Projectile shot : self.level().getEntitiesOfClass(Projectile.class, self.getBoundingBox().inflate(7), shot -> shot.getOwner() instanceof LivingEntity owner
                && owner != self && self.isFoe(owner))) {
            Vec3 way = self.getBoundingBox().getCenter().subtract(shot.position());
            if (shot.getDeltaMovement().lengthSqr() > 0.04 && shot.getDeltaMovement().normalize().dot(way.normalize()) > 0.9) {
                dodgeAt = self.tickCount + 12;
                if (self.getRandom().nextFloat() < 0.2F + skill() * 0.55F) {
                    slip(way);
                }
                return;
            }
        }
    }

    /** Tenta desviar ou bloquear. Devolve {@code true} se o golpe não encosta; um bloqueio só enfraquece o golpe. */
    boolean avoids(DamageSource source) {
        if (self.tickCount < safeUntil) {
            return true;
        }
        if (engaged < ALERT_TICKS || self.move() != null || !isReady() || !(source.getEntity() instanceof LivingEntity attacker)) {
            return false;
        }
        Vec3 way = self.position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
        if (way.dot(self.ahead()) > 0.2 || self.getRandom().nextFloat() > 0.12F + skill() * 0.38F) {
            return false;
        }
        if (self.style() == Style.GUARDIAN || self.style() == Style.WARRIOR) {
            tire();
            self.raiseGuard(12);
            self.setGesture(Gesture.GUARD);
            return false;
        }
        slip(way);
        return true;
    }

    private void slip(Vec3 way) {
        tire();
        safeUntil = self.tickCount + 5;
        Vec3 side = new Vec3(-way.z, 0, way.x).normalize().scale(self.getRandom().nextBoolean() ? 0.62 : -0.62);
        self.setDeltaMovement(side.x + way.x * 0.2, 0.18, side.z + way.z * 0.2);
        self.hasImpulse = true;
        self.particles(ParticleTypes.CLOUD, self.position().add(0, 0.2, 0), 7, 0.25, 0.03);
        self.sound(SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.9F, 1.5F);
    }
}
