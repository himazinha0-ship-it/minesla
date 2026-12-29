package dev.minesla.rpg.stats;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.party.Parties;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModDataMaps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public final class StatEvents {
    /** O jogo bloqueia golpes enquanto o contador do alvo está acima deste valor. */
    private static final int VANILLA_BLOCKED_TICKS = 10;

    /** Um boss vale várias vezes o que a vida dele sugere. */
    private static final int BOSS_XP = 2;

    /** Cada amigo do grupo por perto aumenta o XP total nisto, o mesmo que aumenta a resistência dos bosses. */
    private static final double PARTY_BONUS = 0.5;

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
            event.setAmount((float) (event.getAmount() / (1.0 + player.getAttributeValue(ModAttributes.RESISTANCE))));
        }
        if (event.getSource().getDirectEntity() instanceof ServerPlayer attacker
                && event.getSource().is(DamageTypes.PLAYER_ATTACK)) {
            event.setInvulnerabilityTicks(VANILLA_BLOCKED_TICKS + blockedTicks(attacker));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer player && !(victim instanceof Player)) {
            shareXp(player, victim);
        }
    }

    /** O XP de uma vitória é do grupo todo que está perto. Quem já está no nível máximo não tira a parte de ninguém. */
    private static void shareXp(ServerPlayer player, LivingEntity victim) {
        List<ServerPlayer> team = new ArrayList<>(Parties.near(player));
        team.add(player);
        team.removeIf(each -> StatService.get(each).isMaxLevel());
        double share = partyShare(killXp(victim), team.size());
        team.forEach(each -> award(each, share * Hunting.xp(each, victim)));
    }

    /** A parte de cada um: com 2 pessoas, 75%; com 3, 67%; com 6, 58%. */
    static double partyShare(int xp, int people) {
        return people < 2 ? xp : xp * (1 + PARTY_BONUS * (people - 1)) / people;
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

    /** Garimpeiro: chance de um minério do mod soltar o dobro. Não vale com toque suave, que soltaria outro bloco de minério. */
    @SubscribeEvent
    public static void onOreDrops(BlockDropsEvent event) {
        Block block = event.getState().getBlock();
        int level = Enchant.PROSPECTOR.level(event.getTool());
        if (level == 0 || !(event.getBreaker() instanceof ServerPlayer player) || !event.getState().is(Tags.Blocks.ORES)
                || !BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Minesla.MOD_ID)
                || event.getDrops().stream().anyMatch(drop -> drop.getItem().is(block.asItem()))
                || player.getRandom().nextFloat() >= Enchant.PROSPECTOR.share(level)) {
            return;
        }
        event.getDrops().forEach(drop -> drop.getItem().setCount(Math.min(drop.getItem().getMaxStackSize(), drop.getItem().getCount() * 2)));
    }

    /**
     * O alvo ignora golpes por 10 ticks, o que anularia a Destreza acima de 2 golpes por segundo.
     * Aqui a espera cai junto com o tempo de recarga do atacante, sem nunca passar da vanilla.
     */
    private static int blockedTicks(ServerPlayer attacker) {
        return Math.clamp(Mth.floor(attacker.getCurrentItemAttackStrengthDelay()), 1, VANILLA_BLOCKED_TICKS);
    }

    /** Metade da vida máxima mais o dano de ataque; criaturas pacíficas valem um quinto disso. */
    static int killXp(LivingEntity victim) {
        double attack = victim.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                ? victim.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0;
        double value = victim.getMaxHealth() / 2.0 + attack;
        if (victim instanceof BossEntity) {
            value *= BOSS_XP;
        }
        return Math.max(1, Mth.floor(victim instanceof Enemy ? value : value / 5.0));
    }

    /** O Aprendiz vale na arma, no cajado ou na ferramenta em qualquer uma das mãos. */
    private static void award(ServerPlayer player, double xp) {
        int level = Math.max(Enchant.APPRENTICE.level(player.getMainHandItem()), Enchant.APPRENTICE.level(player.getOffhandItem()));
        int amount = StatService.scaled(xp * (1 + Enchant.APPRENTICE.share(level)));
        if (amount > 0 && !(player instanceof FakePlayer)) {
            StatService.addXp(player, amount);
        }
    }
}
