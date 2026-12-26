package dev.minesla.rpg.kingdom.gateway;

import dev.minesla.rpg.kingdom.fame.Fame;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.people.CityLife;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Isles;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Quem pode entrar em Estelária: só Cavaleiros Honorários de pelo menos dois outros reinos. Quem passa sem poder, pelo portão ou por cima
 * da muralha, é perseguido até sair do End ou morrer. Quem perde o direito lá dentro tem dois minutos para ir embora.
 */
public final class Watch {
    public static final int KNIGHTED_IN = 2;
    /** Segundos para sair de quem perdeu o direito já dentro da cidade. */
    public static final int GRACE = 120;
    /** Até onde vai a cidade, contada da muralha: a ilha inteira, com as pontas. */
    private static final int ISLAND = 60;
    /** Quantos guardas ficam atrás de cada invasor. */
    private static final int PURSUERS = 5;

    /** Valores do attachment; os positivos são os segundos que faltam para sair. */
    public static final int OUTSIDE = 0;
    public static final int HUNTED = -1;
    public static final int ADMITTED = -2;

    private Watch() {}

    public static boolean isHunted(Player player) {
        return player.getExistingData(ModAttachments.STAR_WATCH).orElse(OUTSIDE) == HUNTED;
    }

    /** Em quantos dos outros reinos o jogador tem o título de Cavaleiro Honorário. */
    public static int knightedIn(Fame fame) {
        return (int) Arrays.stream(Country.values()).filter(country -> country != Country.ESTELARIA
                && fame.titles().contains(Title.of(country, Standing.KNIGHT))).count();
    }

    public static boolean mayEnter(ServerPlayer player) {
        Fame fame = Reputation.of(player);
        return player.isCreative() || player.isSpectator() || knightedIn(fame) >= KNIGHTED_IN
                || fame.titles().contains(Title.HERO_OF_SIX) && !Reputation.isWanted(player, Country.ESTELARIA);
    }

    /** O estado depois de mais um segundo. */
    public static int next(int state, boolean inside, boolean allowed) {
        if (state == HUNTED) {
            return HUNTED;
        }
        if (!inside) {
            return OUTSIDE;
        }
        if (allowed) {
            return ADMITTED;
        }
        return switch (state) {
            case OUTSIDE -> HUNTED;
            case ADMITTED -> GRACE;
            default -> state == 1 ? HUNTED : state - 1;
        };
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 3 && player.isAlive() && player.level().dimension() == Level.END) {
            Site site = KingdomMap.lone(player.serverLevel());
            if (site != null) {
                check(player.serverLevel(), player, site);
            }
        }
    }

    private static void check(ServerLevel level, ServerPlayer player, Site site) {
        int before = player.getData(ModAttachments.STAR_WATCH);
        if (before == HUNTED && (player.isCreative() || player.isSpectator())) {
            before = OUTSIDE;
        }
        boolean allowed = mayEnter(player);
        int distance = site.distance(player.getBlockX(), player.getBlockZ());
        int after = next(before, distance <= ISLAND, allowed);
        if (after != before) {
            player.setData(ModAttachments.STAR_WATCH, after);
        }
        if (after == HUNTED) {
            if (before != HUNTED) {
                warn(player, "message.minesla.star_watch.hunted", ChatFormatting.RED);
                player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1, 0.5F);
            }
            if (player.tickCount % 80 < 20) {
                CityLife.pursue(level, site, player, PURSUERS);
            }
        } else if (after > 0) {
            if (before == ADMITTED) {
                warn(player, "message.minesla.star_watch.lost", ChatFormatting.GOLD);
                player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1, 0.8F);
            }
            player.displayClientMessage(Component.translatable("message.minesla.star_watch.leave", after / 60, String.format("%02d", after % 60))
                    .withStyle(ChatFormatting.GOLD), true);
        } else if (after == ADMITTED) {
            GateScenes.arrive(player, site);
        } else if (!allowed && Isles.isBridge(player.getBlockX(), player.getBlockZ()) && player.tickCount % 60 < 20) {
            player.displayClientMessage(Component.translatable("message.minesla.star_watch.halt", knightedIn(Reputation.of(player)), KNIGHTED_IN)
                    .withStyle(ChatFormatting.RED), true);
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1, 0.6F);
        }
    }

    private static void warn(ServerPlayer player, String key, ChatFormatting color) {
        player.sendSystemMessage(Component.translatable(key).withStyle(color));
    }

    /** Fora do End ninguém mais persegue. A morte também apaga, porque o attachment não é copiado. */
    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        event.getEntity().removeData(ModAttachments.STAR_WATCH);
    }
}
