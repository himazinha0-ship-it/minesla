package dev.minesla.rpg.combat;

import dev.minesla.rpg.artifact.SetPowers;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.enchant.EnchantCombat;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.registry.ModAttributes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

/**
 * O crítico do mod: cada acerto de arma, habilidade, magia ou flecha sorteia pela chance do jogador. Pular não conta mais.
 * Só artefatos mudam a chance e o dano.
 */
public final class Criticals {
    private Criticals() {}

    /** O próximo acerto deste jogador será crítico, seja qual for a chance dele. */
    public static void forceNext(ServerPlayer player) {
        CombatService.state(player).forcedCritical = true;
    }

    /** Se o dano que está acontecendo agora é crítico. Vale até o próximo acerto, então leia no próprio evento de dano. */
    public static boolean wasCritical(ServerPlayer attacker) {
        return CombatService.state(attacker).critical;
    }

    private static boolean isAttack(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) || source.is(MagicService.SPELL_DAMAGE) || source.getDirectEntity() instanceof Projectile;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onVanillaCritical(CriticalHitEvent event) {
        event.setCriticalHit(false);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CombatState state = CombatService.state(player);
        state.critical = false;
        if (!isAttack(event.getSource()) || event.getEntity() == player) {
            return;
        }
        state.critical = state.forcedCritical || player.getRandom().nextDouble() < player.getAttributeValue(ModAttributes.CRIT_CHANCE);
        state.forcedCritical = false;
        float amount = event.getAmount() * SetPowers.damage(player, event.getEntity(), event.getSource().is(MagicService.SPELL_DAMAGE))
                * EnchantCombat.damage(player, event.getEntity(), event.getSource())
                * Hunting.damage(player, event.getEntity(), event.getSource());
        event.setAmount(state.critical ? amount * (float) (1 + player.getAttributeValue(ModAttributes.CRIT_DAMAGE)) : amount);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !isAttack(event.getSource())
                || event.getEntity() == player || event.getNewDamage() <= 0) {
            return;
        }
        boolean critical = wasCritical(player);
        if (critical) {
            var target = event.getEntity();
            player.serverLevel().sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(),
                    12, target.getBbWidth() * 0.3, target.getBbHeight() * 0.2, target.getBbWidth() * 0.3, 0.4);
            player.serverLevel().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_CRIT,
                    player.getSoundSource(), 0.8F, 1);
        }
        SetPowers.onHit(player, event.getEntity(), event.getNewDamage(), event.getSource().is(MagicService.SPELL_DAMAGE), critical);
        EnchantCombat.onHit(player, event.getEntity(), event.getNewDamage(), event.getSource());
    }
}
