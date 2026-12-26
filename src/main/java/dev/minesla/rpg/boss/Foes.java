package dev.minesla.rpg.boss;

import dev.minesla.rpg.kingdom.adventure.Fighter;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.StatService;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Quem um perigo ou disparo pode ferir. Os mesmos efeitos servem aos bosses e às armas que eles soltam. */
public final class Foes {
    /** Criatura do mod que ajusta o próprio dano ao nível do alvo. */
    public interface Striker {
        boolean strike(Entity direct, LivingEntity target, float amount);
    }

    private Foes() {}

    /** Nível do jogador, de 0 a 1. */
    public static float levelOf(Player player) {
        return (float) StatService.get(player).level() / PlayerStats.MAX_LEVEL;
    }

    public static List<LivingEntity> in(LivingEntity owner, AABB area) {
        return owner instanceof ServerPlayer player ? SkillCast.enemies(player, area)
                : owner.level().getEntitiesOfClass(LivingEntity.class, area, target -> isFoe(owner, target));
    }

    public static boolean isFoe(LivingEntity owner, LivingEntity target) {
        if (owner instanceof Fighter fighter) {
            return target.isAlive() && fighter.isFoe(target);
        }
        return owner instanceof ServerPlayer player ? SkillCast.isEnemy(player, target)
                : target != owner && target.isAlive() && !(target instanceof Enemy) && !(target instanceof ArmorStand)
                        && target.canBeSeenAsEnemy();
    }

    /** @param direct o que encostou no alvo; o próprio dono, em um golpe corpo a corpo */
    public static boolean hurt(LivingEntity owner, Entity direct, LivingEntity target, float amount) {
        if (owner instanceof ServerPlayer player) {
            return MagicService.hurt(player, direct, target, amount);
        }
        return owner instanceof Striker striker && striker.strike(direct, target, amount);
    }
}
