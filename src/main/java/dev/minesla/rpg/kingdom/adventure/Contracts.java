package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestScenes;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.party.Parties;
import dev.minesla.rpg.party.SharedQuests;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** Contratos de caça: quem mais está atrás do alvo e quem fica com o prêmio. */
public final class Contracts implements Life.Chase {
    /** Chance de alguém disputar um contrato recém-aceito. */
    private static final float RIVAL = 0.6F;

    private final ServerLevel level;

    Contracts(ServerLevel level) {
        this.level = level;
    }

    public static boolean isContract(Quest quest) {
        return quest.id().startsWith("contract_");
    }

    /** Se o alvo está solto. */
    public static boolean isOpen(ServerLevel level, QuestDef def) {
        Outlaw outlaw = def.type() == QuestType.BOUNTY ? Outlaw.byId(def.target()) : null;
        Journeyer state = outlaw == null ? null : AdventureData.of(level).outlaw(outlaw);
        return def.type() != QuestType.BOUNTY || state != null && state.task != Task.JAILED;
    }

    private static String quarry(ServerPlayer player, Quest quest) {
        return player.getUUID() + "/" + quest.id();
    }

    /** Um contrato aceito pode interessar a mais alguém: um aventureiro livre e com nível para ele. */
    public static void accepted(ServerPlayer player, Quest quest) {
        ServerLevel level = player.server.overworld();
        AdventureData data = AdventureData.of(level);
        RandomSource random = player.getRandom();
        if (data.heroes.isEmpty() || random.nextFloat() > RIVAL) {
            return;
        }
        List<Hero> able = Arrays.stream(Hero.values()).filter(hero -> hero.rank().ordinal() >= quest.rank() - 1 && hero.rank().ordinal() <= quest.rank() + 2)
                .filter(hero -> switch (data.heroes.get(hero).task) {
                    case HIRED, INJURED, HUNTING, WORKING, OBSTACLE -> false;
                    default -> true;
                }).toList();
        if (!able.isEmpty()) {
            challenge(player, quest, able.get(random.nextInt(able.size())));
        }
    }

    static void challenge(ServerPlayer player, Quest quest, Hero hero) {
        ServerLevel level = player.server.overworld();
        Journeyer state = AdventureData.of(level).heroes.get(hero);
        String quarry = quarry(player, quest);
        Realm.Place place = Adventures.life(level).chase().where(quarry);
        if (place == null) {
            return;
        }
        state.chase(quarry, place);
        player.sendSystemMessage(Component.translatable("message.minesla.rival", hero.fullName, hero.level, quest.title()).withStyle(ChatFormatting.YELLOW));
    }

    private @Nullable ServerPlayer holder(String quarry) {
        return quarry.isEmpty() ? null : level.getServer().getPlayerList().getPlayer(UUID.fromString(quarry.substring(0, quarry.indexOf('/'))));
    }

    private @Nullable Quest quest(ServerPlayer player, String quarry) {
        return player == null ? null : Guild.find(player, quarry.substring(quarry.indexOf('/') + 1)).filter(quest -> !quest.isDone()).orElse(null);
    }

    @Override
    public @Nullable Realm.Place where(String quarry) {
        Quest quest = quest(holder(quarry), quarry);
        QuestDef def = quest == null ? null : QuestDef.get(quest.id());
        if (def == null) {
            return null;
        }
        String name = "quest.minesla." + quest.id();
        if (def.type() == QuestType.BOUNTY) {
            Journeyer target = AdventureData.of(level).outlaws.get(Outlaw.byId(def.target()));
            return target == null || target.task == Task.JAILED ? null : new Realm.Place((int) target.x, (int) target.z, name);
        }
        if (quest.located()) {
            return new Realm.Place(quest.x(), quest.z(), name);
        }
        // Um boss: a dungeon dele perto de quem ofereceu ou, se for em outra dimensão, um portal na saída da cidade.
        var site = KingdomMap.sites(level).stream().filter(each -> quest.giver().startsWith(each.key() + ":")).findFirst().orElse(null);
        if (site == null) {
            return null;
        }
        DungeonTheme theme = Arrays.stream(DungeonTheme.values()).filter(each -> each.boss() != null && def.target().endsWith(":" + each.boss().id()))
                .findFirst().orElse(null);
        Realm.Place den = theme != null && Adventures.life(level).realm() instanceof KingdomRealm realm ? realm.dungeon(theme, site.x(), site.z()) : null;
        return den == null ? new Realm.Place(site.x() + site.size() / 2 + 90, site.z(), name) : new Realm.Place(den.x(), den.z(), name);
    }

    @Override
    public void won(Hero hero, String quarry) {
        ServerPlayer player = holder(quarry);
        Quest quest = quest(player, quarry);
        if (quest == null) {
            return;
        }
        QuestDef def = QuestDef.get(quest.id());
        long today = level.getDayTime() / Life.DAY;
        Outlaw outlaw = def.type() == QuestType.BOUNTY ? Outlaw.byId(def.target()) : null;
        if (outlaw != null) {
            Adventures.life(level).jail(outlaw, hero.fullName);
        } else {
            AdventureData.of(level).tell(today, "contract", hero.fullName, "#quest.minesla." + quest.id());
        }
        // Quem caçava o mesmo alvo no grupo também perde: ele já foi pego.
        Parties.mates(level.getServer(), player.getUUID()).forEach(mate -> {
            Quest same = SharedQuests.open(mate, quest);
            if (same != null) {
                lose(mate, same, hero.fullName);
            }
        });
        lose(player, quest, hero.fullName);
    }

    private static void lose(ServerPlayer player, Quest quest, String winner) {
        QuestScenes.cancel(player, quest);
        Journey.change(player, before -> before.without(quest));
        player.sendSystemMessage(Component.translatable("message.minesla.rival_won", winner, quest.title()).withStyle(ChatFormatting.RED));
        player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1, 0.8F);
    }

    /** Um procurado caiu de verdade. O contrato é de quem o venceu, ou de quem contratou quem o venceu. */
    static void captured(ServerLevel level, Villain villain, @Nullable Entity killer) {
        Outlaw outlaw = villain.outlaw();
        AdventureData data = AdventureData.of(level);
        ServerPlayer winner = killer instanceof ServerPlayer player ? player : null;
        String captor = killer instanceof Adventurer hero ? hero.hero().fullName : winner != null ? winner.getGameProfile().getName() : "?";
        if (killer instanceof Adventurer hero && data.patrons.get(hero.hero()) instanceof UUID patron) {
            winner = level.getServer().getPlayerList().getPlayer(patron);
        }
        if (killer == null && level.getNearestPlayer(villain, 48) instanceof ServerPlayer near) {
            // Caiu de um penhasco ou na lava durante a perseguição: vale para quem estava em cima dele.
            winner = near;
            captor = near.getGameProfile().getName();
        }
        Adventures.life(level).jail(outlaw, captor);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            Quest quest = Guild.find(player, outlaw.contract()).filter(open -> !open.isDone()).orElse(null);
            if (quest != null) {
                if (player == winner || winner != null && player.distanceTo(villain) < 48) {
                    Guild.deliver(player, quest);
                } else {
                    lose(player, quest, captor);
                }
            }
        }
    }

    /** O rival daquele contrato, ou {@code null}. */
    static @Nullable Hero rival(AdventureData data, ServerPlayer player, Quest quest) {
        String quarry = quarry(player, quest);
        return data.heroes.entrySet().stream().filter(entry -> entry.getValue().quarry.equals(quarry)).map(java.util.Map.Entry::getKey).findFirst().orElse(null);
    }
}
