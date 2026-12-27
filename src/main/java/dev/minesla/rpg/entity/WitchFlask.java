package dev.minesla.rpg.entity;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.magic.ManaStatus;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Frasco da Bruxa do Charco. Estoura em quem acertar ou no chão e respinga em volta. */
public final class WitchFlask extends ThrowableItemProjectile {
    public enum Brew {
        /** Envenena. */
        VENOM(0x86D828),
        /** Lama que gruda nos pés. */
        MUD(0x6B4A2C),
        /** Névoa que apaga a visão e bebe um quinto da mana. */
        MIST(0x9A4CE0);

        private final int color;

        Brew(int color) {
            this.color = color;
        }
    }

    private static final double SPLASH = 1.8;
    private static final double SPEED = 0.8;
    private static final float MANA = 0.2F;

    private Brew brew = Brew.VENOM;
    private float damage;

    public WitchFlask(EntityType<? extends WitchFlask> type, Level level) {
        super(type, level);
    }

    /** Arremessa em arco para cair onde o alvo está agora. */
    public static WitchFlask toss(LivingEntity owner, Brew brew, LivingEntity target, float damage) {
        WitchFlask flask = new WitchFlask(ModEntities.WITCH_FLASK.get(), owner.level());
        flask.setOwner(owner);
        flask.brew = brew;
        flask.damage = damage;
        ItemStack look = new ItemStack(Items.SPLASH_POTION);
        look.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(brew.color), List.of()));
        flask.setItem(look);
        flask.setPos(owner.getEyePosition().add(owner.getForward().multiply(1, 0, 1).normalize().scale(0.4)));
        Vec3 way = target.getBoundingBox().getCenter().subtract(flask.position());
        double ticks = Math.max(1, way.horizontalDistance() / SPEED);
        // O ar tira 1% da velocidade por tick.
        double drag = 1 + ticks * 0.005;
        flask.setDeltaMovement(way.x / ticks * drag, way.y / ticks * drag + flask.getDefaultGravity() * ticks / 2, way.z / ticks * drag);
        owner.level().addFreshEntity(flask);
        return flask;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SPLASH_POTION;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && getOwner() instanceof LivingEntity owner && target instanceof LivingEntity living
                && Foes.isFoe(owner, living);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (getOwner() instanceof LivingEntity owner) {
            for (LivingEntity target : Foes.in(owner, getBoundingBox().inflate(SPLASH))) {
                if (Foes.hurt(owner, this, target, damage)) {
                    afflict(target);
                }
            }
        }
        level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | brew.color), getX(), getY() + 0.3, getZ(), 50,
                SPLASH / 2, 0.4, SPLASH / 2, 1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.HOSTILE, 1, 0.8F);
        discard();
    }

    private void afflict(LivingEntity target) {
        switch (brew) {
            case VENOM -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), getOwner());
            case MUD -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), getOwner());
            case MIST -> {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), getOwner());
                if (target instanceof Player player) {
                    ManaStatus.drain(player, ManaStatus.max(player) * MANA);
                }
            }
        }
    }
}
