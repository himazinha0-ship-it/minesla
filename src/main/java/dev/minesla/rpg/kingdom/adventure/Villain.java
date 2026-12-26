package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.network.SpeechPayload;
import dev.minesla.rpg.registry.ModItems;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Um procurado, ou um caçador de recompensas atrás de um jogador procurado. */
public final class Villain extends Fighter implements Enemy {
    /** Vida em que um procurado tenta fugir. */
    private static final float SCARED = 0.35F;
    private static final int RUN_TICKS = 180;

    private @Nullable Outlaw outlaw;
    private Journeyer state;
    /** Quem um caçador de recompensas persegue. */
    private @Nullable UUID prey;
    private int flasks;
    private boolean ran;
    private int running;
    private Vec3 away = Vec3.ZERO;

    public Villain(EntityType<? extends Villain> type, Level level) {
        super(type, level);
        xpReward = 30;
    }

    public void become(Outlaw outlaw, Journeyer state) {
        this.outlaw = outlaw;
        this.state = state;
        train(outlaw.level, outlaw.style, outlaw.weapon(), outlaw.signature);
        setHealth(getMaxHealth() * Math.max(0.2F, state.health));
        flasks = outlaw.level >= 110 ? 1 : 0;
        setSkin("outlaw_" + outlaw.id());
        setCustomName(Component.translatable("name.minesla.level", outlaw.fullName, outlaw.level).withStyle(ChatFormatting.RED));
        setCustomNameVisible(true);
    }

    /** @param number de 0 a 2, a aparência */
    void hunt(ServerPlayer player, int level, int number) {
        prey = player.getUUID();
        Style[] styles = {Style.WARRIOR, Style.ARCHER, Style.ROGUE};
        String[] weapons = {"mithril_sword", "minecraft:bow", "mithril_dagger"};
        train(level, styles[number], Hero.item(weapons[number]), null);
        setSkin("hunter_" + number);
        setCustomName(Component.translatable("name.minesla.bounty_hunter", level).withStyle(ChatFormatting.RED));
        setTarget(player);
    }

    @Override
    protected int potions() {
        return flasks;
    }

    @Override
    protected void usePotion() {
        flasks--;
    }

    public @Nullable Outlaw outlaw() {
        return outlaw;
    }

    public boolean isAfter(Player player) {
        return player.getUUID().equals(prey);
    }

    @Override
    public boolean isFoe(LivingEntity target) {
        if (target == this || !target.isAlive() || target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (prey != null) {
            return target.getUUID().equals(prey) || target instanceof Adventurer && target == getLastHurtByMob();
        }
        return target instanceof Player || target instanceof Adventurer || target instanceof Citizen guard && guard == getLastHurtByMob();
    }

    @Override
    protected @Nullable LivingEntity seek() {
        if (running > 0) {
            return null;
        }
        if (prey != null) {
            return level().getPlayerByUUID(prey) instanceof Player player && isFoe(player) ? player : null;
        }
        if (getLastHurtByMob() != null && isFoe(getLastHurtByMob())) {
            return getLastHurtByMob();
        }
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16, 7, 16), other -> isFoe(other) && hasLineOfSight(other)).stream()
                .min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Override
    protected void customServerAiStep() {
        if (outlaw == null && prey == null) {
            discard();
            return;
        }
        if (running > 0) {
            setTarget(null);
        }
        super.customServerAiStep();
        if (outlaw == null) {
            return;
        }
        if (tickCount % 20 == 0) {
            state.x = getX();
            state.z = getZ();
            state.health = getHealth() / getMaxHealth();
        }
        if (running > 0) {
            run();
        } else if (getTarget() == null && tickCount % 80 == 0) {
            if (state.task.isMoving() && state.distance() < 6) {
                Adventures.life((ServerLevel) level()).hide(outlaw);
            } else if (state.task.isMoving()) {
                double[] step = state.heading(Adventures.life((ServerLevel) level()).realm(), 14);
                BlockPos next = Adventures.ground((ServerLevel) level(), getX() + step[0], getZ() + step[1]);
                getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, 0.8);
            } else {
                getNavigation().moveTo(getX() + random.nextInt(9) - 4, getY(), getZ() + random.nextInt(9) - 4, 0.6);
            }
        }
    }

    /** Foge uma vez. Se ninguém o alcançar, some no mapa e reaparece em outro esconderijo; se alcançarem, luta até o fim. */
    private void run() {
        running--;
        if (tickCount % 10 == 0) {
            BlockPos next = Adventures.ground((ServerLevel) level(), getX() + away.x * 14, getZ() + away.z * 14);
            getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, 1.45);
            Player near = level().getNearestPlayer(this, 60);
            if (near == null || distanceTo(near) > 44) {
                Adventures.life((ServerLevel) level()).move(outlaw);
                discard();
            }
        }
        if (running == 0) {
            SpeechPayload.say(this, Component.translatable("outlaw.minesla.cornered"));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && outlaw != null && !ran && isAlive() && getHealth() < getMaxHealth() * SCARED && source.getEntity() instanceof LivingEntity attacker
                && !level().isClientSide) {
            ran = true;
            running = RUN_TICKS;
            away = position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
            particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 0.8, 0), 40, 0.9, 0.02);
            sound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.8F);
            SpeechPayload.say(this, Component.translatable("outlaw.minesla.flee"));
            setTarget(null);
        }
        return hurt;
    }

    boolean isMoving() {
        return state != null && state.task == Task.HEADING;
    }

    Journeyer state() {
        return state;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (byPlayer) {
            spawnAtLocation(new ItemStack(ModItems.CROWN.get(), 10 + random.nextInt(10)));
            int bags = fighterLevel() / 50;
            if (bags > 0) {
                spawnAtLocation(new ItemStack(ModItems.CROWN_BAG.get(), bags));
            }
            spawnAtLocation(Goods.find(fighterLevel(), random).stack());
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }
}
