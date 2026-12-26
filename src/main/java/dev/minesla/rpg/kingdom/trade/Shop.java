package dev.minesla.rpg.kingdom.trade;

import dev.minesla.rpg.gear.KingdomArmorItem;
import dev.minesla.rpg.gear.KingdomWeaponItem;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.ShopPayload;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Compra e venda com Coroas. O servidor confere preço, limite do dia, dinheiro e itens. */
public final class Shop {
    /** Desconto de quem é Amigo do reino, em %. */
    public static final int DISCOUNT = 10;

    private Shop() {}

    /** Alguns balcões também fazem serviços: neles a conversa vem antes da loja. */
    public static void open(ServerPlayer player, Citizen keeper) {
        if (!Services.open(player, keeper)) {
            browse(player, keeper);
        }
    }

    static void browse(ServerPlayer player, Citizen keeper) {
        Resident person = keeper.resident();
        if (Reputation.isWanted(player, person.site().country())) {
            SpeechPayload.say(keeper, Component.translatable("talk.minesla.closed"));
            return;
        }
        ShopStock stock = ShopStock.of(person.shop());
        PacketDistributor.sendToPlayer(player, new ShopPayload(keeper.getId(), person.shop().displayName(),
                Component.translatable("gui.minesla.served_by", person.name()),
                rows(player, person, stock.sells(), "b"), rows(player, person, stock.buys(), "s")));
    }

    private static List<ShopPayload.Row> rows(ServerPlayer player, Resident person, List<ShopStock.Line> lines, String side) {
        List<ShopPayload.Row> rows = new ArrayList<>();
        Country country = person.site().country();
        Market market = Market.of(player.serverLevel());
        for (int i = 0; i < lines.size(); i++) {
            ShopStock.Line line = lines.get(i);
            if (line.fits(country)) {
                rows.add(new ShopPayload.Row(i, new ItemStack(item(line), line.count()),
                        side.equals("b") ? discounted(player, country, market.price(country, line)) : market.price(country, line),
                        market.trend(country, line.item()),
                        side.equals("b") && isReserved(player, country, line) ? ShopPayload.RESERVED : left(player, country, line, side)));
            }
        }
        return rows;
    }

    /** As armas e a armadura da guarda são só para Cavaleiros Honorários daquele reino. */
    private static boolean isReserved(ServerPlayer player, Country country, ShopStock.Line line) {
        return (item(line) instanceof KingdomWeaponItem || item(line) instanceof KingdomArmorItem)
                && !Reputation.standing(player, country).atLeast(Standing.KNIGHT);
    }

    /** Amigos do reino pagam menos. Arredonda para cima, para nada sair de graça. */
    public static int discounted(int price) {
        return (int) Math.ceil(price * (100 - DISCOUNT) / 100.0);
    }

    private static int discounted(ServerPlayer player, Country country, int price) {
        return Reputation.standing(player, country).atLeast(Standing.FRIEND) ? discounted(price) : price;
    }

    private static Item item(ShopStock.Line line) {
        return BuiltInRegistries.ITEM.get(line.item());
    }

    private static String counter(Country country, ShopStock.Line line, String side) {
        return side + ":" + country.id() + ":" + line.item();
    }

    private static int left(ServerPlayer player, Country country, ShopStock.Line line, String side) {
        return Math.max(0, line.limit() - Journey.get(player).count(counter(country, line, side), Journey.today(player)));
    }

    /** @param action {@code buy} ou {@code sell}, do ponto de vista do jogador */
    public static void trade(ServerPlayer player, Citizen keeper, String action, String detail, int amount) {
        if (Services.act(player, keeper, action)) {
            return;
        }
        Resident person = keeper.resident();
        ShopStock stock = ShopStock.of(person.shop());
        boolean buying = action.equals("buy");
        List<ShopStock.Line> lines = buying ? stock.sells() : stock.buys();
        int index;
        try {
            index = Integer.parseInt(detail);
        } catch (NumberFormatException exception) {
            return;
        }
        Country country = person.site().country();
        if (!buying && !action.equals("sell") || index < 0 || index >= lines.size() || !lines.get(index).fits(country)) {
            return;
        }
        ShopStock.Line line = lines.get(index);
        if (Reputation.isWanted(player, country) || buying && isReserved(player, country, line)) {
            browse(player, keeper);
            return;
        }
        String side = buying ? "b" : "s";
        int times = Math.clamp(amount, 1, 64);
        times = Math.min(times, left(player, country, line, side));
        if (!buying) {
            times = Math.min(times, held(player.getInventory(), item(line)) / line.count());
        }
        // O preço anda a cada troca, então uma compra grande sai mais cara no fim do que no começo.
        Market market = Market.of(player.serverLevel());
        int purse = Journey.get(player).coins();
        long sum = 0;
        int done = 0;
        while (done < times) {
            int price = market.price(country, line);
            price = buying ? discounted(player, country, price) : price;
            if (buying && sum + price > purse) {
                break;
            }
            sum += price;
            done++;
            market.traded(country, line, !buying);
        }
        if (done > 0) {
            int total = done;
            long paid = buying ? -sum : sum;
            Journey.change(player, before -> before.withCoins(paid).counted(counter(country, line, side), total, Journey.today(player)));
            if (buying) {
                Bank.give(player, item(line), total * line.count());
            } else {
                remove(player.getInventory(), item(line), total * line.count());
            }
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, buying ? 1.2F : 1.5F);
        } else {
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1);
        }
        browse(player, keeper);
    }

    /** Só pilhas sem dano nem dados próprios: ninguém vende sem querer a espada encantada. */
    private static boolean sellable(ItemStack stack, Item item) {
        return stack.is(item) && stack.getComponentsPatch().isEmpty();
    }

    public static int held(Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            total += sellable(stack, item) ? stack.getCount() : 0;
        }
        return total;
    }

    public static void remove(Inventory inventory, Item item, int amount) {
        for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (sellable(stack, item)) {
                int taken = Math.min(amount, stack.getCount());
                stack.shrink(taken);
                amount -= taken;
            }
        }
    }
}
