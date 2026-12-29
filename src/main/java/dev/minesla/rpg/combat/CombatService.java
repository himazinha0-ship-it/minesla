package dev.minesla.rpg.combat;

import dev.minesla.rpg.artifact.SetPowers;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.enchant.EnchantCombat;
import dev.minesla.rpg.gear.SetPower;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.network.CombatActionPayload;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Regras de roll, parry e habilidades. Os testes {@code can*} valem nos dois lados; as ações, só no servidor. */
public final class CombatService {
    public static final float ROLL_COST = 25;
    public static final int ROLL_TICKS = 10;
    /** Ticks do roll em que golpes não acertam. */
    static final int ROLL_INVULNERABLE_TICKS = 7;

    public static final float PARRY_COST = 15;
    public static final int PARRY_TICKS = 14;
    /** Ticks iniciais do parry que anulam o golpe. Depois deles, o dano só é reduzido. */
    static final int PERFECT_PARRY_TICKS = 6;
    static final float LATE_PARRY_DAMAGE = 0.5F;
    private static final int STUN_TICKS = 40;
    private static final int BOSS_STUN_TICKS = 15;

    private CombatService() {}

    public static CombatState state(Player player) {
        return player.getData(ModAttachments.COMBAT_STATE);
    }

    /** Montado dá para golpear, aparar e conjurar; o roll e as habilidades de arma são de quem está a pé. */
    public static boolean canAct(Player player) {
        return player.isAlive() && !player.isSpectator() && (!player.isPassenger() || player.getVehicle() instanceof Mount) && !player.isSleeping()
                && !player.isFallFlying() && !player.hasEffect(ModEffects.STUNNED);
    }

    public static boolean hasEnergy(Player player, float cost) {
        return player.getAbilities().instabuild || CombatStatus.energy(player) >= costFor(player, cost);
    }

    /** O que uma ação gasta de verdade, com o buff da armadura. */
    private static float costFor(Player player, float cost) {
        return cost * (1 - SetPower.strength(player, SetPower.Kind.ENDURANCE));
    }

    /** O preço do roll com o Passo Leve, antes do buff da armadura. */
    public static float rollCost(Player player) {
        return ROLL_COST * (1 - Enchant.LIGHT_STEP.share(Enchant.LIGHT_STEP.worn(player)));
    }

    public static boolean canRoll(Player player) {
        return canAct(player) && !player.isPassenger() && !player.isInWater() && !player.isInLava() && !player.getAbilities().flying;
    }

    public static boolean canParry(Player player) {
        return canAct(player) && WeaponSkill.of(player.getMainHandItem()) != null;
    }

    /** A habilidade da arma na mão principal, ou {@code null} se ela não pode ser usada agora. */
    public static @Nullable WeaponSkill usableSkill(Player player) {
        WeaponSkill skill = WeaponSkill.of(player.getMainHandItem());
        return skill != null && canAct(player) && !player.isPassenger() && CombatStatus.cooldown(player, skill) == 0 ? skill : null;
    }

    /** @param yaw direção do roll, em graus */
    public static void roll(ServerPlayer player, float yaw) {
        CombatState state = state(player);
        if (!Float.isFinite(yaw) || state.busy(player) || !canRoll(player) || !pay(player, rollCost(player))) {
            return;
        }
        state.rollStart = player.tickCount;
        state.busyUntil = player.tickCount + ROLL_TICKS;
        player.stopUsingItem();
        if (Enchant.VOID_STEP.worn(player) > 0 && voidStep(player, yaw)) {
            return;
        }
        broadcast(player, CombatAction.ROLL, Mth.wrapDegrees(yaw));
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F, 0.6F);
        player.serverLevel().sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.1, player.getZ(),
                6, 0.25, 0.05, 0.25, 0.02);
    }

    /** O roll com o Passo do Vazio: some e aparece adiante. Não atravessa paredes; sem espaço, o roll é o normal. */
    private static boolean voidStep(ServerPlayer player, float yaw) {
        Vec3 from = player.position();
        Vec3 way = Vec3.directionFromRotation(0, yaw);
        for (double distance = Enchant.VOID_STEP.value(1); distance >= 1; distance -= 0.5) {
            Vec3 to = SkillCast.standingRoom(player, from.add(way.scale(distance)));
            if (to != null) {
                SkillCast.particles(player, ParticleTypes.REVERSE_PORTAL, from.add(0, 1, 0), 40, 0.3, 0.1);
                player.teleportTo(to.x, to.y, to.z);
                player.fallDistance = 0;
                SkillCast.particles(player, ParticleTypes.REVERSE_PORTAL, to.add(0, 1, 0), 40, 0.3, 0.1);
                broadcast(player, CombatAction.VOID_STEP, Mth.wrapDegrees(yaw));
                sound(player, SoundEvents.PLAYER_TELEPORT, 0.6F, 1.5F);
                return true;
            }
        }
        return false;
    }

    public static void parry(ServerPlayer player) {
        CombatState state = state(player);
        if (state.busy(player) || !canParry(player) || !pay(player, PARRY_COST)) {
            return;
        }
        state.parryStart = player.tickCount;
        state.parryRewarded = false;
        state.busyUntil = player.tickCount + PARRY_TICKS;
        player.stopUsingItem();
        broadcast(player, CombatAction.PARRY, player.getYRot());
        sound(player, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.8F, 1.4F);
    }

    public static void useSkill(ServerPlayer player) {
        CombatState state = state(player);
        WeaponSkill skill = usableSkill(player);
        if (skill == null || state.busy(player) || state.cast != null || !pay(player, skill.cost())) {
            return;
        }
        if (!player.getAbilities().instabuild) {
            CombatStatus.startCooldown(player, skill);
        }
        begin(player, skill.duration(), skill.newCast());
        broadcast(player, CombatAction.startOf(skill), player.getYRot());
    }

    /** Prende o jogador a uma habilidade ou magia, se ele não estiver no meio de outra ação. */
    public static boolean begin(ServerPlayer player, int duration, SkillCast cast) {
        CombatState state = state(player);
        if (state.busy(player) || state.cast != null) {
            return false;
        }
        state.busyUntil = player.tickCount + duration;
        state.cast = cast;
        SetPowers.onCast(player);
        player.stopUsingItem();
        return true;
    }

    /** Repete uma magia daqui a alguns ticks, sem prender o jogador. */
    public static void echo(ServerPlayer player, int delay, SkillCast cast) {
        CombatState state = state(player);
        state.echo = cast;
        state.echoAt = player.tickCount + delay;
    }

    /** Golpe defendido na hora certa: devolve a energia, solta o jogador para revidar e atordoa quem bateu. */
    static void parrySucceeded(ServerPlayer player, @Nullable LivingEntity attacker) {
        CombatState state = state(player);
        if (attacker != null) {
            boolean boss = attacker.getType().is(Tags.EntityTypes.BOSSES);
            attacker.addEffect(new MobEffectInstance(ModEffects.STUNNED, boss ? BOSS_STUN_TICKS : STUN_TICKS,
                    0, false, false, true), player);
            attacker.knockback(0.5, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
        }
        // Vários golpes no mesmo parry: todos são anulados, mas a recompensa, o som e o brilho saem uma vez só.
        if (state.parryRewarded) {
            return;
        }
        state.parryRewarded = true;
        EnchantCombat.onParry(player);
        state.busyUntil = player.tickCount;
        CombatStatus.refund(player, costFor(player, PARRY_COST));
        player.heal(player.getMaxHealth() * SetPower.strength(player, SetPower.Kind.PARRY_HEAL));
        broadcast(player, CombatAction.PARRY_SUCCESS, player.getYRot());
        sound(player, SoundEvents.SHIELD_BLOCK, 1.0F, 1.5F);
        sound(player, SoundEvents.ANVIL_LAND, 0.35F, 1.9F);
        Vec3 spark = player.getEyePosition().add(player.getLookAngle().scale(0.9)).subtract(0, 0.3, 0);
        player.serverLevel().sendParticles(ParticleTypes.CRIT, spark.x, spark.y, spark.z, 18, 0.1, 0.1, 0.1, 0.5);
        player.serverLevel().sendParticles(ParticleTypes.FLASH, spark.x, spark.y, spark.z, 1, 0, 0, 0, 0);
    }

    private static boolean pay(ServerPlayer player, float cost) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        if (!hasEnergy(player, cost)) {
            return false;
        }
        CombatStatus.spend(player, costFor(player, cost));
        return true;
    }

    public static void broadcast(ServerPlayer player, CombatAction action, float yaw) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new CombatActionPayload(player.getId(), action, yaw));
    }

    public static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound,
                SoundSource.PLAYERS, volume, pitch);
    }
}
