package dev.minesla.rpg.stats;

import dev.minesla.rpg.MineslaConfig;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModDataMaps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public final class StatEvents {
    private StatEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StatService.applyModifiers(player);
        }
    }

    /** Por último, para rodar depois que o NeoForge copiou o progresso para o novo corpo. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StatService.applyModifiers(player);
            player.setHealth(event.isWasDeath() ? player.getMaxHealth() : event.getOriginal().getHealth());
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            double reduction = player.getAttributeValue(ModAttributes.DAMAGE_REDUCTION);
            event.setAmount((float) (event.getAmount() * (1.0 - reduction)));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer player && !(victim instanceof Player)) {
            award(player, killXp(victim));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) {
            return;
        }
        Integer xp = event.getState().getBlockHolder().getData(ModDataMaps.MINING_XP);
        Item blockItem = event.getState().getBlock().asItem();
        // Sem XP quando o próprio bloco cai (toque suave), senão daria para recolocar e minerar sem fim.
        boolean droppedItself = event.getDrops().stream().anyMatch(drop -> drop.getItem().is(blockItem));
        if (xp != null && !event.getDrops().isEmpty() && !droppedItself) {
            award(player, xp);
        }
    }

    /** Metade da vida máxima mais o dano de ataque; criaturas pacíficas valem um quinto disso. */
    static int killXp(LivingEntity victim) {
        double attack = victim.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                ? victim.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0;
        double value = victim.getMaxHealth() / 2.0 + attack;
        return Math.max(1, Mth.floor(victim instanceof Enemy ? value : value / 5.0));
    }

    private static void award(ServerPlayer player, int xp) {
        int amount = (int) Math.round(xp * MineslaConfig.XP_MULTIPLIER.get());
        if (amount > 0 && !(player instanceof FakePlayer)) {
            StatService.addXp(player, amount);
        }
    }
}
