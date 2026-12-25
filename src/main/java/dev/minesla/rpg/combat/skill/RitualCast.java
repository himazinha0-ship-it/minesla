package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;

/** Adaga do Ritual: troca parte da vida por um tempo batendo mais forte. */
public final class RitualCast extends SkillCast {
    private static final float HEALTH_COST = 0.15F;
    private static final int DURATION = 240;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < 6) {
            return true;
        }
        // Tira a vida direto: armadura e Defesa não barateiam o preço, e ele nunca mata.
        player.setHealth(Math.max(1, player.getHealth() - player.getMaxHealth() * HEALTH_COST));
        player.addEffect(new MobEffectInstance(ModEffects.BLOOD_PACT, DURATION, 0, false, false, true));
        particles(player, ParticleTypes.CRIMSON_SPORE, player.position().add(0, 1, 0), 60, 0.5, 0.2);
        particles(player, ParticleTypes.DAMAGE_INDICATOR, player.position().add(0, 1, 0), 8, 0.3, 0.1);
        CombatService.sound(player, SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, 1.0F, 0.6F);
        CombatService.sound(player, SoundEvents.WARDEN_HEARTBEAT, 1.2F, 1.2F);
        return false;
    }
}
