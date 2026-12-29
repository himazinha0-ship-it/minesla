package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.decor.GuildBoardBlock;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Adventurer;
import dev.minesla.rpg.kingdom.adventure.HeroTalk;
import dev.minesla.rpg.kingdom.border.BorderTalk;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.court.Court;
import dev.minesla.rpg.kingdom.court.Emissary;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.GuildTrade;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.home.HouseTour;
import dev.minesla.rpg.kingdom.trade.Bank;
import dev.minesla.rpg.kingdom.trade.Shop;
import dev.minesla.rpg.kingdom.travel.Travel;
import dev.minesla.rpg.network.GuildPayload;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Conversas: quem tem serviço abre a tela dele; o resto responde com uma frase curta. */
public final class Talk {
    private static final double REACH = 8;
    private static final int LINES = 4;
    private static final int PATRON_LINES = 8;
    private static final int DOING_LINES = 2;

    private Talk() {}

    static void start(ServerPlayer player, Citizen citizen) {
        Resident person = citizen.resident();
        for (Quest quest : Journey.get(player).quests()) {
            if (quest.type() == QuestType.PARCEL && !quest.isDone() && quest.place().equals(person.key())) {
                Guild.deliverTogether(player, quest);
                if (quest.id().equals(Wars.TRUCE)) {
                    Wars.agree(player);
                }
                SpeechPayload.say(citizen, Component.translatable("talk.minesla.parcel"));
                return;
            }
        }
        if (Reputation.isWanted(player, person.site().country()) && person.job() != Job.EMISSARY && person.job() != Job.SHOPKEEPER) {
            SpeechPayload.say(citizen, Component.translatable("talk.minesla.closed"));
            return;
        }
        switch (person.job()) {
            case SHOPKEEPER -> Shop.open(player, citizen);
            case CLERK -> openGuild(player, citizen);
            case COACHMAN -> Travel.open(player, citizen);
            case BANKER -> Bank.open(player, citizen);
            case RULER -> Court.open(player, citizen);
            case EMISSARY -> Emissary.open(player, citizen);
            case REALTOR -> HouseTour.open(player, citizen);
            default -> SpeechPayload.say(citizen, line(player, person));
        }
    }

    private static MutableComponent line(ServerPlayer player, Resident person) {
        String country = person.site().country().id();
        if (person.job() == Job.PATRON && player.getRandom().nextInt(3) > 0) {
            return Component.translatable("talk.minesla.patron." + player.getRandom().nextInt(PATRON_LINES));
        }
        Errand errand = person.errand(player.serverLevel().getDayTime());
        if (errand != null && player.getRandom().nextInt(5) < 2) {
            return Component.translatable("talk.minesla.doing." + errand.doing().id() + "." + player.getRandom().nextInt(DOING_LINES));
        }
        int roll = player.getRandom().nextInt(6);
        if (roll == 0 && player.serverLevel().isNight()) {
            return Component.translatable("talk.minesla." + country + ".night." + player.getRandom().nextInt(LINES));
        }
        if (roll <= 2) {
            return Component.translatable("talk.minesla." + country + ".any." + player.getRandom().nextInt(8));
        }
        if (person.job() == Job.PATRON) {
            return Component.translatable("talk.minesla." + country + ".any." + player.getRandom().nextInt(8));
        }
        return Component.translatable("talk.minesla." + country + "." + (person.job() == Job.SENTINEL ? Job.GUARD : person.job()).id() + "." + player.getRandom().nextInt(LINES));
    }

    /** As missões do balcão, vistas pelo quadro. Quem é procurado também não é atendido aqui. */
    public static void board(ServerPlayer player, Citizen clerk) {
        if (Reputation.isWanted(player, clerk.resident().site().country())) {
            player.displayClientMessage(Component.translatable("talk.minesla.closed"), true);
        } else {
            openGuild(player, clerk);
        }
    }

    private static void openGuild(ServerPlayer player, Citizen clerk) {
        Resident person = clerk.resident();
        String trial = Guild.trial(player, person.site().country());
        int left = Guild.REWARDS_PER_DAY - Journey.get(player).count("r:" + person.site().country().id(), Journey.today(player));
        List<String> ready = Journey.get(player).quests().stream().filter(quest -> Guild.isReady(player, quest)).map(Quest::id).toList();
        PacketDistributor.sendToPlayer(player, new GuildPayload(clerk.getId(), person.site().country().id(), Guild.offers(player, person), ready,
                trial == null ? "" : trial,
                new GuildPayload.Desk(Math.max(0, left), GuildTrade.daysLeft(player), person.site().isCapital(), GuildTrade.sales(player, person))));
    }

    /** Um pedido vindo de uma tela aberta. Só vale perto da pessoa certa. */
    public static void act(ServerPlayer player, int entityId, String action, String detail, int amount) {
        if (action.equals("abandon")) {
            Guild.abandon(player, detail);
            return;
        }
        if (action.equals("title") || action.equals("untitle")) {
            Reputation.wear(player, detail, action.equals("title"));
            return;
        }
        Entity entity = player.level().getEntity(entityId);
        if (entity instanceof Adventurer adventurer && player.isAlive() && !player.isSpectator() && player.distanceToSqr(entity) <= REACH * REACH) {
            HeroTalk.act(player, adventurer, action, detail);
            return;
        }
        if (entity instanceof Soldier soldier && player.isAlive() && !player.isSpectator() && player.distanceToSqr(entity) <= REACH * REACH) {
            BorderTalk.act(player, soldier, action, detail);
            return;
        }
        if (!(entity instanceof Citizen citizen) || citizen.resident() == null || !player.isAlive() || player.isSpectator()
                || player.distanceToSqr(citizen) > REACH * REACH && !GuildBoardBlock.isAt(player, citizen)) {
            return;
        }
        Resident person = citizen.resident();
        switch (person.job()) {
            case CLERK -> {
                if (action.equals("accept")) {
                    Guild.accept(player, person, detail);
                } else if (action.equals("claim")) {
                    Guild.claim(player, person, detail);
                } else if (action.equals("breaker")) {
                    Guild.buyBreaker(player, detail);
                } else if (action.equals("sell")) {
                    GuildTrade.sell(player, person, detail, amount);
                }
                openGuild(player, citizen);
            }
            case BANKER -> Bank.act(player, citizen, action, amount);
            case RULER -> Court.act(player, citizen, action, detail);
            case EMISSARY -> Emissary.act(player, citizen, action, detail);
            case SHOPKEEPER -> Shop.trade(player, citizen, action, detail, amount);
            case COACHMAN -> {
                if (action.equals("ride")) {
                    Travel.ride(player, citizen, detail);
                }
            }
            default -> { }
        }
    }
}
