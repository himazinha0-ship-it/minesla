package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.border.Caravan.Goods;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.festival.FestivalTalk;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.people.Dialogue;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.network.DialoguePayload;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** As conversas nas estradas e nos postos: mercadores, vendedores, comandantes, mensageiros e, sobre a guerra, também os reis. */
public final class BorderTalk {
    private static final int LINES = 3;

    private BorderTalk() {}

    public static Component role(Soldier soldier) {
        return Component.translatable("border.minesla.role." + soldier.duty().name().toLowerCase(java.util.Locale.ROOT), soldier.country().displayName());
    }

    private static Component line(ServerPlayer player, String key, Object... args) {
        return Component.translatable("border.minesla." + key + "." + player.getRandom().nextInt(LINES), args);
    }

    static void open(ServerPlayer player, Soldier soldier) {
        if (Reputation.isWanted(player, soldier.country())) {
            SpeechPayload.say(soldier, Component.translatable("talk.minesla.closed"));
            return;
        }
        switch (soldier.duty()) {
            case MERCHANT -> {
                Convoy convoy = Convoys.of(soldier.unit());
                if (convoy != null) {
                    merchant(player, soldier, convoy, line(player, convoy.isRobbedBy(player) ? "robbed" : "merchant"));
                }
            }
            case VENDOR -> goods(player, soldier, Stalls.of(soldier, Journey.today(player)), line(player, "vendor"));
            case MESSENGER -> war(player, soldier, role(soldier), "war", "");
            case COMMANDER -> commander(player, soldier);
            case HOST, CHEF, MUSICIAN, REVELER -> FestivalTalk.open(player, soldier);
            default -> SpeechPayload.say(soldier, line(player, soldier.duty() == Duty.WARRIOR ? "warrior" : "guard"));
        }
    }

    public static void act(ServerPlayer player, Soldier soldier, String action, String detail) {
        if (!soldier.isAlive() || Reputation.isWanted(player, soldier.country()) && !action.equals("loot")) {
            return;
        }
        if (soldier.duty() == Duty.HOST || soldier.duty() == Duty.CHEF) {
            FestivalTalk.act(player, soldier, action, detail);
            return;
        }
        if (action.startsWith("war")) {
            if (soldier.duty() == Duty.MESSENGER || soldier.duty() == Duty.COMMANDER) {
                war(player, soldier, role(soldier), action, detail);
            }
            return;
        }
        if (soldier.duty() == Duty.VENDOR && action.equals("buy")) {
            List<Goods> goods = Stalls.of(soldier, Journey.today(player));
            buy(player, soldier, goods, detail);
            goods(player, soldier, goods, Component.translatable("border.minesla.sold"));
        } else if (soldier.duty() == Duty.MERCHANT && Convoys.of(soldier.unit()) instanceof Convoy convoy) {
            travelling(player, soldier, convoy, action, detail);
        }
    }

    // Na estrada

    private static void merchant(ServerPlayer player, Soldier soldier, Convoy convoy, Component text) {
        convoy.listen();
        Dialogue dialogue = new Dialogue(soldier, role(soldier), text);
        if (convoy.isRobbedBy(player) || !convoy.isDefended()) {
            dialogue.choice("loot", "", Component.translatable("border.minesla.ask.loot"), !convoy.isDefended() && !convoy.isFighting());
        }
        if (!convoy.isRobbedBy(player)) {
            boolean mine = Integer.valueOf(soldier.unit()).equals(BorderData.of(player.serverLevel()).escorts.get(player.getUUID()));
            dialogue.choice("escort", "", Component.translatable(mine ? "border.minesla.ask.escorting" : "border.minesla.ask.escort",
                    Convoys.reward(player.serverLevel(), convoy.caravan, true)), !mine && !convoy.isFighting());
            dialogue.choice("trade", "", Component.translatable("border.minesla.ask.trade"));
            dialogue.choice("where", "", Component.translatable("border.minesla.ask.where"));
            if (convoy.isDefended()) {
                dialogue.choice("rob", "", Component.translatable("border.minesla.ask.rob"));
            }
        }
        dialogue.open(player);
    }

    private static void travelling(ServerPlayer player, Soldier soldier, Convoy convoy, String action, String detail) {
        convoy.listen();
        switch (action) {
            case "escort" -> {
                if (!convoy.isFighting() && !convoy.isRobbedBy(player)) {
                    Convoys.escort(player, convoy);
                    merchant(player, soldier, convoy, Component.translatable("border.minesla.escort.thanks"));
                }
            }
            case "trade" -> goods(player, soldier, convoy.caravan.cargo(), Component.translatable("border.minesla.trade"));
            case "buy" -> {
                buy(player, soldier, convoy.caravan.cargo(), detail);
                goods(player, soldier, convoy.caravan.cargo(), Component.translatable("border.minesla.sold"));
            }
            case "where" -> merchant(player, soldier, convoy, Component.translatable("border.minesla.where", convoy.caravan.bound().displayName(),
                    KingdomMap.outposts(player.serverLevel()).get(convoy.caravan.post()).displayName()));
            case "rob" -> new Dialogue(soldier, role(soldier), Component.translatable("border.minesla.rob.sure"))
                    .choice("rob_now", "", Component.translatable("border.minesla.rob.yes")).choice("back", "", Component.translatable("border.minesla.rob.no")).open(player);
            case "rob_now" -> {
                SpeechPayload.say(soldier, Component.translatable("border.minesla.rob.shout"));
                convoy.rob(player);
                close(player);
            }
            case "loot" -> {
                if (!convoy.isDefended() && !convoy.isFighting()) {
                    close(player);
                    Convoys.loot(player, convoy);
                }
            }
            default -> open(player, soldier);
        }
    }

    private static void close(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, DialoguePayload.CLOSE);
    }

    /** Uma banca: cada mercadoria é uma resposta. */
    public static void goods(ServerPlayer player, Soldier seller, List<Goods> goods, Component text) {
        Dialogue dialogue = new Dialogue(seller, role(seller), text);
        for (int i = 0; i < goods.size(); i++) {
            Goods each = goods.get(i);
            dialogue.choice("buy", String.valueOf(i), Component.translatable("border.minesla.goods", each.count(), BuiltInRegistries.ITEM.get(each.item()).getDescription(),
                    Stalls.price(player, seller.country(), each)), Stalls.canBuy(player, seller, each));
        }
        if (seller.duty() == Duty.MERCHANT) {
            dialogue.choice("back", "", Component.translatable("border.minesla.back"));
        }
        dialogue.open(player);
    }

    public static void buy(ServerPlayer player, Soldier seller, List<Goods> goods, String detail) {
        if (detail.matches("\\d") && Integer.parseInt(detail) < goods.size()) {
            Stalls.buy(player, seller, goods.get(Integer.parseInt(detail)));
        }
    }

    // No posto

    private static void commander(ServerPlayer player, Soldier soldier) {
        if (Wars.isAt(player.serverLevel(), soldier.unit())) {
            war(player, soldier, role(soldier), "war", "");
            return;
        }
        Country holder = BorderData.of(player.serverLevel()).holder(soldier.unit());
        SpeechPayload.say(soldier, holder == null ? Component.translatable("border.minesla.commander.shared")
                : Component.translatable(holder == soldier.country() ? "border.minesla.commander.held" : "border.minesla.commander.lost", holder.displayName()));
    }

    /** Como vai a guerra, e de que lado o jogador fica. */
    public static void war(ServerPlayer player, Entity speaker, Component role, String action, String detail) {
        War war = BorderData.of(player.serverLevel()).war();
        if (war == null) {
            return;
        }
        Country here = speaker instanceof Soldier soldier ? soldier.country()
                : speaker instanceof dev.minesla.rpg.kingdom.people.Citizen citizen ? citizen.resident().site().country() : war.first();
        if (action.equals("war_side")) {
            Country side = null;
            for (Country each : new Country[] {war.first(), war.second()}) {
                side = each.id().equals(detail) ? each : side;
            }
            Wars.choose(player, side);
            close(player);
            return;
        }
        if (action.equals("war_truce")) {
            Wars.negotiate(player, here);
            close(player);
            return;
        }
        @Nullable Country mine = war.side(player.getUUID());
        long hours = Math.max(0, (war.battleAt - BorderData.of(player.serverLevel()).time()) / 1000);
        Component text = Component.translatable(mine != null ? "border.minesla.war.chosen" : war.begun ? "border.minesla.war.late" : "border.minesla.war.news",
                war.first().displayName(), war.second().displayName(), KingdomMap.outposts(player.server.overworld()).get(war.post()).displayName(),
                war.battle(), war.wins(war.first()), war.wins(war.second()), hours, mine == null ? "" : mine.displayName());
        Dialogue dialogue = new Dialogue(speaker, role, text);
        if (!war.begun) {
            for (Country side : new Country[] {war.first(), war.second()}) {
                dialogue.choice("war_side", side.id(), Component.translatable("border.minesla.war.side", side.displayName(), war.against(side).displayName()),
                        Wars.canChoose(player, war, side));
            }
            dialogue.choice("war_side", "none", Component.translatable("border.minesla.war.neutral"));
        }
        dialogue.choice("war_truce", "", Component.translatable(Wars.canNegotiate(player, war) ? "border.minesla.war.truce" : "border.minesla.war.truce_locked"),
                Wars.canNegotiate(player, war));
        dialogue.open(player);
    }
}
