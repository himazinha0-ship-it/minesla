package dev.minesla.rpg.kingdom.fame;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.people.Bandit;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.stats.StatService;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** O único lugar que muda reputação e títulos. Só roda no servidor. */
public final class Reputation {
    public static final int HURT_SOMEONE = -5;
    public static final int KILLED_SOMEONE = -40;
    public static final int HIT_A_RULER = -30;
    /** Reputação por bandido vencido no país, até {@link #BANDITS_PER_DAY} por dia. */
    private static final int BANDIT = 1;
    private static final int BANDITS_PER_DAY = 10;
    private static final int[] QUEST = {4, 6, 10, 15, 25, 40, 70};

    private Reputation() {}

    public static Fame of(Player player) {
        return Journey.get(player).fame();
    }

    public static Standing standing(Player player, Country country) {
        return of(player).standing(country);
    }

    public static boolean isWanted(Player player, Country country) {
        return of(player).in(country) < 0;
    }

    /** O que uma missão da guilda vale no reino dela. */
    public static int forQuest(int rank) {
        return QUEST[rank];
    }

    public static void add(ServerPlayer player, Country country, int amount) {
        Fame before = of(player);
        int points = Math.clamp(before.in(country) + amount, Fame.LOWEST, Fame.HIGHEST);
        if (points == before.in(country)) {
            return;
        }
        change(player, before.with(country, points));
        int change = points - before.in(country);
        player.displayClientMessage(Component.translatable("message.minesla.reputation", change > 0 ? "+" + change : String.valueOf(change),
                country.displayName(), points).withStyle(change > 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        if (before.in(country) >= 0 && points < 0) {
            player.sendSystemMessage(Component.translatable("message.minesla.wanted", country.displayName()).withStyle(ChatFormatting.RED));
            player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 0.6F);
        } else if (before.in(country) < 0 && points >= 0) {
            player.sendSystemMessage(Component.translatable("message.minesla.pardoned", country.displayName()).withStyle(ChatFormatting.GREEN));
        }
    }

    public static void earn(ServerPlayer player, Title title) {
        change(player, of(player).with(title));
    }

    public static void feat(ServerPlayer player, String what, int value) {
        change(player, of(player).withFeat(what, value));
    }

    /** O jogador pôs ou tirou um título na tela. */
    public static void wear(ServerPlayer player, String id, boolean on) {
        for (Title title : Title.values()) {
            if (title.getSerializedName().equals(id)) {
                change(player, on ? of(player).wearing(title) : of(player).without(title));
            }
        }
    }

    private static void change(ServerPlayer player, Fame after) {
        Fame before = of(player);
        if (after.equals(before)) {
            return;
        }
        Journey.change(player, journey -> journey.withFame(after));
        if (!after.worn().equals(before.worn())) {
            StatService.applyModifiers(player);
            show(player);
        }
        for (Title title : after.titles()) {
            if (!before.titles().contains(title)) {
                announce(player, title);
            }
        }
    }

    private static void announce(ServerPlayer player, Title title) {
        player.sendSystemMessage(Component.translatable("message.minesla.title_earned", title.displayName().copy().withStyle(ChatFormatting.GOLD),
                title.effect()).withStyle(ChatFormatting.YELLOW));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 15));
        player.connection.send(new ClientboundSetSubtitleTextPacket(title.effect()));
        player.connection.send(new ClientboundSetTitleTextPacket(title.displayName().copy().withStyle(ChatFormatting.GOLD)));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.1F);
    }

    /** Conta a todos por perto os títulos em uso, para eles aparecerem acima do nome. */
    private static void show(ServerPlayer player) {
        player.setData(ModAttachments.SHOWN_TITLE, of(player).worn().stream().map(Title::getSerializedName).collect(Collectors.joining(",")));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            show(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            show(player);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 100 == 7) {
            Fame before = of(player);
            change(player, before.on(Math.max(1, Journey.today(player))));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        if (event.getEntity() instanceof BossEntity boss) {
            for (Player each : boss.level().players()) {
                if (each instanceof ServerPlayer player && player.isAlive() && player.distanceToSqr(boss) < 48 * 48) {
                    feat(player, "boss:" + boss.kind().id(), of(player).feat("boss:" + boss.kind().id()) + 1);
                    if (java.util.Arrays.stream(BossKind.values()).filter(kind -> !kind.isQuest()).allMatch(kind -> of(player).feat("boss:" + kind.id()) > 0)) {
                        earn(player, Title.DUNGEON_LORD);
                    }
                }
            }
        } else if (event.getEntity() instanceof Bandit bandit && event.getSource().getEntity() instanceof ServerPlayer player
                && bandit.level().dimension() == Level.OVERWORLD) {
            Country country = Country.at(bandit.getX(), bandit.getZ());
            long day = Journey.today(player);
            if (country != null && Journey.get(player).count("bandits", day) < BANDITS_PER_DAY) {
                Journey.change(player, before -> before.counted("bandits", 1, day));
                add(player, country, BANDIT);
            }
        }
    }
}
