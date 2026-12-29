package dev.minesla.rpg.stats;

import dev.minesla.rpg.MineslaConfig;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.bestiary.Bestiary;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.fame.Fame;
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
    private static final ResourceLocation HEARTS_ID = Minesla.id("title_hearts");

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

    /** O XP depois do multiplicador da configuração. */
    public static int scaled(double xp) {
        return (int) Math.round(xp * MineslaConfig.XP_MULTIPLIER.get());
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
                put(instance, stat.modifierId(), bonus.amount(points), bonus.operation());
                put(instance, stat.honorId(), honor(player, stat), Operation.ADD_MULTIPLIED_TOTAL);
            }
        }
        if (health != null) {
            put(health, HEARTS_ID, fame.hearts() * 2, Operation.ADD_VALUE);
        }
        Artifacts.applyModifiers(player);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void put(AttributeInstance instance, ResourceLocation id, double amount, Operation operation) {
        if (amount == 0) {
            instance.removeModifier(id);
        } else {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    /** O rank da guilda, os títulos em uso e os capítulos completos do Bestiário, somados, multiplicam o resultado dos pontos e do equipamento, sem respeitar o teto dos pontos. */
    public static double honor(Player player, Stat stat) {
        Journey journey = Journey.get(player);
        int chapters = stat == Stat.DEFENSE ? 0 : Bestiary.get(player).chapters() * Hunting.CHAPTER_PERCENT;
        return (journey.guildRank().bonus + journey.fame().percent(stat) + chapters) / 100.0;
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
