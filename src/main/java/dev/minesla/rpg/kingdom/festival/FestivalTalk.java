package dev.minesla.rpg.kingdom.festival;

import dev.minesla.rpg.kingdom.border.BorderTalk;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.people.Dialogue;
import dev.minesla.rpg.network.DialoguePayload;
import dev.minesla.rpg.network.SpeechPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** As conversas da festa: quem apresenta o jogo, quem vende e quem só quer dançar. */
public final class FestivalTalk {
    private FestivalTalk() {}

    public static void open(ServerPlayer player, Soldier person) {
        Fair fair = Festival.at(person.country());
        if (fair == null) {
            return;
        }
        switch (person.duty()) {
            case HOST -> host(player, person, fair, Component.translatable("festival.minesla.host." + person.country().id()));
            case CHEF -> BorderTalk.goods(player, person, fair.goods(person.unit()), Component.translatable("festival.minesla.stall." + person.unit()));
            default -> SpeechPayload.say(person, Component.translatable("festival.minesla.cheer." + player.getRandom().nextInt(6)));
        }
    }

    private static void host(ServerPlayer player, Soldier host, Fair fair, Component text) {
        boolean won = Fair.hasPrize(player, host.country());
        new Dialogue(host, BorderTalk.role(host), text)
                .choice("play", "", Component.translatable(won ? "festival.minesla.ask.again" : "festival.minesla.ask.play"), fair.game() == null)
                .choice("rules", "", Component.translatable("festival.minesla.ask.rules"))
                .choice("feast", "", Component.translatable("festival.minesla.ask.feast")).open(player);
    }

    public static void act(ServerPlayer player, Soldier person, String action, String detail) {
        Fair fair = Festival.at(person.country());
        if (fair == null) {
            return;
        }
        if (person.duty() == Duty.CHEF) {
            if (action.equals("buy")) {
                BorderTalk.buy(player, person, fair.goods(person.unit()), detail);
                BorderTalk.goods(player, person, fair.goods(person.unit()), Component.translatable("border.minesla.sold"));
            }
            return;
        }
        switch (action) {
            case "play" -> {
                if (fair.start(player)) {
                    PacketDistributor.sendToPlayer(player, DialoguePayload.CLOSE);
                } else {
                    host(player, person, fair, Component.translatable("festival.minesla.busy"));
                }
            }
            case "rules" -> host(player, person, fair, Component.translatable("festival.minesla.rules." + person.country().id()));
            case "feast" -> host(player, person, fair, Component.translatable("festival.minesla.feast." + person.country().id()));
            default -> { }
        }
    }
}
