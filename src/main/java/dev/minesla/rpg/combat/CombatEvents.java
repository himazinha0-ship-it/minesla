package dev.minesla.rpg.combat;

import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class CombatEvents {
    /** Cosseno do meio ângulo do parry: defende um arco de 140 graus à frente. */
    private static final double PARRY_ARC = Math.cos(Math.toRadians(70));

    private CombatEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CombatState state = CombatService.state(player);
        if (state.cast != null && (!player.isAlive() || player.hasEffect(ModEffects.STUNNED) || !state.cast.tick(player))) {
            state.cast = null;
        }
        if (state.echo != null && player.tickCount >= state.echoAt
                && (!player.isAlive() || player.hasEffect(ModEffects.STUNNED) || !state.echo.tick(player))) {
            state.echo = null;
        }
    }

    /** Antes da Defesa, para o parry e o roll decidirem se o golpe chega a acontecer. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (source.getDirectEntity() instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.STUNNED)) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !comesFromAttack(source)) {
            return;
        }
        CombatState state = CombatService.state(player);
        if (player.tickCount - state.rollStart < CombatService.ROLL_INVULNERABLE_TICKS) {
            event.setCanceled(true);
            return;
        }
        int parryAge = player.tickCount - state.parryStart;
        if (parryAge >= CombatService.PARRY_TICKS || !isInFront(player, source)) {
            return;
        }
        if (parryAge < CombatService.PERFECT_PARRY_TICKS && !source.is(DamageTypeTags.IS_EXPLOSION)) {
            event.setCanceled(true);
            boolean melee = source.getDirectEntity() == source.getEntity();
            CombatService.parrySucceeded(player,
                    melee && source.getEntity() instanceof LivingEntity attacker ? attacker : null);
        } else {
            event.setAmount(event.getAmount() * CombatService.LATE_PARRY_DAMAGE);
            CombatService.sound(player, SoundEvents.SHIELD_BLOCK, 0.7F, 0.8F);
        }
    }

    /** Golpes, projéteis e explosões. Queda, fogo, fome e afins não podem ser evitados com roll ou parry. */
    private static boolean comesFromAttack(DamageSource source) {
        return source.getDirectEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION);
    }

    private static boolean isInFront(ServerPlayer player, DamageSource source) {
        Vec3 origin = source.getSourcePosition();
        if (origin == null) {
            return false;
        }
        Vec3 toAttacker = origin.subtract(player.position()).multiply(1, 0, 1);
        return toAttacker.lengthSqr() < 0.01
                || toAttacker.normalize().dot(Vec3.directionFromRotation(0, player.getYRot())) >= PARRY_ARC;
    }

    /** Não dá para bater com a arma normalmente no meio de um roll ou de uma habilidade. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatState state = CombatService.state(player);
            if (state.rolling(player) || state.cast != null) {
                event.setCanceled(true);
            }
        }
    }

    /** Com duas armas, o botão direito é o golpe da mão secundária, então o item dela não é usado. */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.OFF_HAND && OffhandCombat.isDualWielding(event.getEntity())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.PASS);
        }
    }
}
