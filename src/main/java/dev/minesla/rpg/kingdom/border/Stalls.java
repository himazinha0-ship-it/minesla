package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.border.Caravan.Goods;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** O que viaja nas caravanas e fica nas barracas dos postos. */
final class Stalls {
    private static final List<ShopKind> KINDS = List.of(ShopKind.FOOD, ShopKind.BAKERY, ShopKind.FARM, ShopKind.BUILDING, ShopKind.HUNTER, ShopKind.TRAVEL);
    private static final int DEAREST = 160;
    private static final int GOODS = 4;
    /** Quantas vezes por dia dá para comprar cada coisa. */
    private static final int PER_DAY = 4;

    private Stalls() {}

    /** Quatro coisas comuns que as lojas daquele país vendem, todas diferentes. */
    static List<Goods> pick(Country country, RandomSource random) {
        List<ShopStock.Line> lines = new ArrayList<>();
        for (ShopKind kind : KINDS) {
            ShopStock.of(kind).sells().stream().filter(line -> line.fits(country) && line.price() <= DEAREST
                    && lines.stream().noneMatch(other -> other.item().equals(line.item()))).forEach(lines::add);
        }
        Collections.shuffle(lines, new Random(random.nextLong()));
        return lines.stream().limit(GOODS).map(line -> new Goods(line.item(), line.count(), line.price())).toList();
    }

    /** As mercadorias de uma barraca mudam todo dia. */
    static List<Goods> of(Soldier vendor, long day) {
        return pick(vendor.country(), RandomSource.create(day * 31 + vendor.unit() * 7L + vendor.getBlockX()));
    }

    /** O mesmo preço das lojas de lá. */
    static int price(ServerPlayer player, Country country, Goods goods) {
        return Market.of(player.serverLevel()).price(country, new ShopStock.Line(goods.item(), goods.count(), goods.price(), 1, Optional.empty()));
    }

    private static String counter(Soldier seller, Goods goods) {
        return "cv:" + seller.duty() + seller.unit() + ":" + goods.item();
    }

    static boolean canBuy(ServerPlayer player, Soldier seller, Goods goods) {
        return Journey.get(player).coins() >= price(player, seller.country(), goods)
                && Journey.get(player).count(counter(seller, goods), Journey.today(player)) < PER_DAY;
    }

    static void buy(ServerPlayer player, Soldier seller, Goods goods) {
        if (canBuy(player, seller, goods)) {
            int price = price(player, seller.country(), goods);
            Journey.change(player, before -> before.withCoins(-price).counted(counter(seller, goods), 1, Journey.today(player)));
            player.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.get(goods.item()), goods.count()));
            player.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.7F, 1);
        }
    }
}
