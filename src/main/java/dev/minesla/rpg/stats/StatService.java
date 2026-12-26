package dev.minesla.rpg.stats;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.fame.Fame;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Único lugar que altera o progresso de um jogador. Só roda no servidor. */
public final class StatService {
    /** Meio coração vale 1: os 20 pontos vanilla menos 10 dão 5 corações. */
    private static final double STARTING_HEALTH_PENALTY = -10.0;
    private static final ResourceLocation STARTING_HEALTH_ID = Minesla.id("starting_health");

    private StatService() {}

    public static PlayerStats get(Player player) {
        return player.getData(ModAttachments.STATS);
    }

    public static void set(ServerPlayer player, PlayerStats stats) {
        PlayerStats before = get(player);
        if (stats.equals(before)) {
            return;
        }
        player.setData(ModAttachments.STATS, stats);
        applyModifiers(player);
        if (stats.level() > before.level()) {
            celebrate(player, stats);
        }
    }

    public static void addXp(ServerPlayer player, int amount) {
        set(player, get(player).withXp(amount));
    }

    /**
     * Reescreve todos os bônus a partir do progresso salvo. São permanentes porque o jogo lê a
     * vida salva antes dos eventos de entrada: sem eles, a vida acima do padrão seria cortada.
     */
    public static void applyModifiers(ServerPlayer player) {
        PlayerStats stats = get(player);
        GuildRank rank = Journey.get(player).guildRank();
        Fame fame = Journey.get(player).fame();
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.addOrReplacePermanentModifier(
                    new AttributeModifier(STARTING_HEALTH_ID, STARTING_HEALTH_PENALTY, Operation.ADD_VALUE));
        }
        for (Stat stat : Stat.values()) {
            int points = stats.points(stat);
            for (Stat.Bonus bonus : stat.bonuses()) {
                AttributeInstance instance = player.getAttribute(bonus.attribute());
                if (instance == null) {
                    continue;
                }
                double amount = Math.min(bonus.atMax(), bonus.amount(points) + extra(rank, fame, stat, bonus));
                if (amount == 0) {
                    instance.removeModifier(stat.modifierId());
                } else {
                    instance.addOrReplacePermanentModifier(new AttributeModifier(stat.modifierId(), amount, bonus.operation()));
                }
            }
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    /** O rank da guilda e o título em uso somam com os pontos, dentro do mesmo teto. */
    private static double extra(GuildRank rank, Fame fame, Stat stat, Stat.Bonus bonus) {
        if (stat == Stat.VITALITY) {
            return (rank.hearts + fame.hearts()) * 2;
        }
        int percent = rank.bonus + fame.percent(stat);
        return bonus.atMax() >= 100 ? percent : percent / 100.0;
    }

    private static void celebrate(ServerPlayer player, PlayerStats stats) {
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                player.getX(), player.getY(0.5), player.getZ(), 40, 0.4, 0.8, 0.4, 0.25);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 40, 12));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(
                "message.minesla.level_up.points", stats.freePoints(), Component.keybind("key.minesla.status"))));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("message.minesla.level_up", stats.level()).withStyle(ChatFormatting.GOLD)));
    }
}
