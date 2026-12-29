package dev.minesla.rpg.gear;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.network.BeamPayload;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;

/** Arma de raio de Trovália: de vez em quando, uma faísca salta do alvo para outro inimigo. */
public final class StormWeaponItem extends KingdomWeaponItem {
    private static final float CHANCE = 0.25F;
    private static final double REACH = 5;
    /** Parte do dano da arma que a faísca leva. */
    private static final float SHARE = 0.4F;

    public StormWeaponItem(ItemLike repair, float damage, float speed, float reach, Properties properties) {
        super(repair, damage, speed, reach, false, (target, attacker) -> { }, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player && player.getRandom().nextFloat() < CHANCE) {
            spark(player, target);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    /** @return {@code false} se não havia outro inimigo ao alcance */
    public static boolean spark(ServerPlayer player, LivingEntity from) {
        Optional<LivingEntity> next = SkillCast.enemies(player, from.getBoundingBox().inflate(REACH)).stream()
                .filter(enemy -> enemy != from && enemy.distanceTo(from) <= REACH && from.hasLineOfSight(enemy))
                .min(Comparator.comparingDouble(from::distanceToSqr));
        next.ifPresent(enemy -> {
            var start = from.getBoundingBox().getCenter();
            var end = enemy.getBoundingBox().getCenter();
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BeamPayload(start, end, School.LIGHTNING, BeamPayload.BOLT));
            SkillCast.particles(player, ParticleTypes.ELECTRIC_SPARK, end, 12, 0.3, 0.2);
            CombatService.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.25F, 1.9F);
            MagicService.hurt(School.LIGHTNING, player, player, enemy, SkillCast.power(player) * SHARE);
        });
        return next.isPresent();
    }
}
