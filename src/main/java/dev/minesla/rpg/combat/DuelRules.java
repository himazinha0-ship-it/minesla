package dev.minesla.rpg.combat;

import dev.minesla.rpg.MineslaConfig;
import dev.minesla.rpg.kingdom.adventure.Fighter;
import dev.minesla.rpg.stats.PlayerStats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Lutas entre iguais: jogadores, aventureiros e procurados. O dano é feito para bosses e acabaria com um duelo em poucos golpes,
 * então aqui ele é cortado pela opção {@code danoEmDuelos}.
 */
public final class DuelRules {
    /** Um aventureiro bate nos seus iguais com esta força no nível 0 e no 300. Contra mobs, a força dele não muda. */
    private static final float FIGHTER_START = 1.6F;
    private static final float FIGHTER_AT_MAX_LEVEL = 3;

    private DuelRules() {}

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || attacker == event.getEntity() || !isDuelist(attacker) || !isDuelist(event.getEntity())
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float scale = MineslaConfig.DUEL_DAMAGE.get().floatValue();
        if (attacker instanceof Fighter fighter) {
            scale *= FIGHTER_START + (FIGHTER_AT_MAX_LEVEL - FIGHTER_START) * fighter.fighterLevel() / PlayerStats.MAX_LEVEL;
        }
        event.setAmount(event.getAmount() * scale);
    }

    private static boolean isDuelist(Entity entity) {
        return entity instanceof Player || entity instanceof Fighter;
    }
}
