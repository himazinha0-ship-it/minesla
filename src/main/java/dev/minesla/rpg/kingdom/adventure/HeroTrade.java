package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.trade.Bank;
import dev.minesla.rpg.kingdom.trade.Shop;
import dev.minesla.rpg.network.ShopPayload;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Negócios com aventureiros: comprar da bolsa deles, vender o que procuram, vestir um deles e trocar item por item. */
public final class HeroTrade {
    /** Quantas coisas cada um procura por dia. */
    private static final int WANTS = 4;
    /** Lotes de cada coisa que ele compra de um jogador por dia. */
    private static final int LOTS = 3;
    /** A partir daqui, o número de uma linha é uma peça de armadura. */
    private static final int ARMOR = 1000;
    /** Trocar sai mais barato que vender uma coisa e comprar a outra. */
    private static final double SWAP = 0.75;

    /** Uma troca do dia: {@code gives} por {@code count} unidades de {@code wants}. */
    record Swap(Goods gives, Goods wants, int count) {
        Component label() {
            return Component.translatable("hero.minesla.swap", gives.count(), gives.stack().getHoverName(), count, wants.stack().getHoverName());
        }
    }

    private HeroTrade() {}

    private static Pack pack(ServerPlayer player, Adventurer adventurer) {
        return AdventureData.of(player.serverLevel()).pack(adventurer.hero());
    }

    private static Random dice(ServerPlayer player, Hero hero, int salt) {
        return new Random(Journey.today(player) * 131 + hero.ordinal() * 31L + salt);
    }

    /** O que ele procura hoje. */
    private static List<Goods> wants(ServerPlayer player, Hero hero) {
        List<Goods> options = new ArrayList<>(Goods.all().stream().filter(each -> each.level() <= hero.level + 40).toList());
        Collections.shuffle(options, dice(player, hero, 1));
        return options.subList(0, Math.min(WANTS, options.size()));
    }

    static void open(ServerPlayer player, Adventurer adventurer) {
        Hero hero = adventurer.hero();
        Pack pack = pack(player, adventurer);
        List<ShopPayload.Row> sells = new ArrayList<>();
        for (Goods each : pack.goods()) {
            sells.add(new ShopPayload.Row(Goods.all().indexOf(each), each.stack(), each.price(), 0, pack.lots(each)));
        }
        List<ShopPayload.Row> buys = new ArrayList<>();
        for (EquipmentSlot slot : Outfit.SLOTS) {
            for (int index = 0; index < Outfit.fitting(hero).size(); index++) {
                Outfit outfit = Outfit.fitting(hero).get(index);
                if (upgrades(hero, pack, slot, index) && Shop.held(player.getInventory(), Hero.item(outfit.item(slot)).getItem()) > 0) {
                    buys.add(new ShopPayload.Row(ARMOR + index * 4 + Outfit.SLOTS.indexOf(slot), Hero.item(outfit.item(slot)),
                            Math.min(pack.coins, outfit.offer(slot)), 0, 1));
                }
            }
        }
        for (Goods each : wants(player, hero)) {
            buys.add(new ShopPayload.Row(Goods.all().indexOf(each), each.stack(), each.offer(), 0, left(player, hero, pack, each)));
        }
        PacketDistributor.sendToPlayer(player, new ShopPayload(adventurer.getId(), Component.translatable("gui.minesla.hero_bag", hero.fullName),
                Component.translatable("gui.minesla.hero_purse", pack.coins, pack.potions), sells, buys));
    }

    private static boolean upgrades(Hero hero, Pack pack, EquipmentSlot slot, int index) {
        return index > Outfit.rank(hero, slot, pack.wears(slot)) && !(slot == EquipmentSlot.HEAD && hero.wearsHat());
    }

    private static int left(ServerPlayer player, Hero hero, Pack pack, Goods each) {
        return Math.min(pack.coins / each.offer(), LOTS - Journey.get(player).count("sold:" + hero.id() + ":" + each.item(), Journey.today(player)));
    }

    /** @param action {@code buy} ou {@code sell}, do ponto de vista do jogador */
    static void trade(ServerPlayer player, Adventurer adventurer, String action, String detail) {
        Hero hero = adventurer.hero();
        Pack pack = pack(player, adventurer);
        int index = detail.matches("\\d{1,4}") ? Integer.parseInt(detail) : -1;
        boolean done = false;
        if (index >= ARMOR && action.equals("sell")) {
            done = dress(player, adventurer, pack, index - ARMOR);
        } else if (index >= 0 && index < Goods.all().size()) {
            Goods goods = Goods.all().get(index);
            if (action.equals("buy") && pack.lots(goods) > 0 && Journey.get(player).coins() >= goods.price()) {
                pack.take(goods);
                pack.coins += goods.price();
                Journey.change(player, before -> before.withCoins(-goods.price()));
                Bank.give(player, goods.stack().getItem(), goods.count());
                done = true;
            } else if (action.equals("sell") && wants(player, hero).contains(goods) && left(player, hero, pack, goods) > 0
                    && Shop.held(player.getInventory(), goods.stack().getItem()) >= goods.count()) {
                Shop.remove(player.getInventory(), goods.stack().getItem(), goods.count());
                pack.keep(goods);
                pack.coins -= goods.offer();
                Journey.change(player, before -> before.withCoins(goods.offer()).counted("sold:" + hero.id() + ":" + goods.item(), 1, Journey.today(player)));
                done = true;
            }
        }
        finish(player, adventurer, done);
        open(player, adventurer);
    }

    /** O jogador vende uma peça melhor que a dele, e ele a veste na hora. Se não tiver tudo, paga o que tem. */
    private static boolean dress(ServerPlayer player, Adventurer adventurer, Pack pack, int code) {
        Hero hero = adventurer.hero();
        List<Outfit> ladder = Outfit.fitting(hero);
        if (code / 4 >= ladder.size()) {
            return false;
        }
        EquipmentSlot slot = Outfit.SLOTS.get(code % 4);
        Outfit outfit = ladder.get(code / 4);
        ItemStack piece = Hero.item(outfit.item(slot));
        if (!upgrades(hero, pack, slot, code / 4) || Shop.held(player.getInventory(), piece.getItem()) < 1) {
            return false;
        }
        int paid = Math.min(pack.coins, outfit.offer(slot));
        Shop.remove(player.getInventory(), piece.getItem(), 1);
        pack.coins -= paid;
        pack.wear(slot, outfit.item(slot));
        Journey.change(player, before -> before.withCoins(paid));
        adventurer.dress();
        return true;
    }

    private static void finish(ServerPlayer player, Adventurer adventurer, boolean done) {
        if (done) {
            AdventureData.of(player.serverLevel()).setDirty();
            SpeechPayload.say(adventurer, HeroTalk.voice(adventurer.hero(), "sold"));
        }
        player.playNotifySound(done ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1);
    }

    /** A troca de hoje, ou {@code null} se ele não tem o que oferecer ou já trocou. */
    static @Nullable Swap swap(ServerPlayer player, Adventurer adventurer) {
        Hero hero = adventurer.hero();
        List<Goods> carried = pack(player, adventurer).goods();
        if (carried.isEmpty() || Journey.get(player).count("swap:" + hero.id(), Journey.today(player)) > 0) {
            return null;
        }
        Random dice = dice(player, hero, 2);
        Goods gives = carried.get(dice.nextInt(carried.size()));
        List<Goods> options = new ArrayList<>(Goods.all());
        Collections.shuffle(options, dice);
        for (Goods wants : options) {
            int count = (int) Math.ceil(gives.price() * SWAP / wants.unitWorth());
            if (wants != gives && wants.level() <= hero.level && count >= 1 && count <= Math.min(32, wants.stack().getMaxStackSize() * 4)) {
                return new Swap(gives, wants, count);
            }
        }
        return null;
    }

    static boolean canSwap(ServerPlayer player, Swap swap) {
        return Shop.held(player.getInventory(), swap.wants.stack().getItem()) >= swap.count;
    }

    static boolean doSwap(ServerPlayer player, Adventurer adventurer) {
        Swap swap = swap(player, adventurer);
        if (swap == null || !canSwap(player, swap)) {
            return false;
        }
        Pack pack = pack(player, adventurer);
        Shop.remove(player.getInventory(), swap.wants.stack().getItem(), swap.count);
        pack.take(swap.gives);
        pack.add(swap.wants, swap.count);
        Journey.change(player, before -> before.counted("swap:" + adventurer.hero().id(), 1, Journey.today(player)));
        Bank.give(player, swap.gives.stack().getItem(), swap.gives.count());
        finish(player, adventurer, true);
        return true;
    }
}
