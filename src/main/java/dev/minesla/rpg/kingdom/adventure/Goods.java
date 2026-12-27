package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * O que um aventureiro acha, leva e negocia.
 *
 * @param item  como em {@link Hero#item}
 * @param count unidades de cada lote
 * @param price Coroas que ele cobra por lote
 * @param level a partir de que nível alguém acha isso
 */
public record Goods(String item, int count, int price, int level) {
    /** Parte do próprio preço que ele paga quando é o jogador quem vende. */
    private static final double BUYS_AT = 0.4;
    /** Nunca paga mais que esta parte do preço das lojas, ou daria para comprar lá e lucrar aqui. */
    private static final double SHOP_SHARE = 0.5;

    private static final List<Goods> ALL = List.of(
            new Goods("minecraft:arrow", 32, 40, 0), new Goods("minecraft:cooked_beef", 12, 50, 0), new Goods("minecraft:torch", 32, 30, 0),
            new Goods("minecraft:iron_ingot", 8, 70, 0), new Goods("minecraft:ender_pearl", 2, 90, 0), new Goods("mithril_ingot", 2, 180, 20),
            new Goods("mana_crystal", 3, 180, 20), new Goods("minecraft:golden_apple", 1, 160, 20), new Goods("minecraft:diamond", 2, 320, 40),
            new Goods("orichalcum_ingot", 2, 380, 40), new Goods("minecraft:experience_bottle", 12, 200, 40), new Goods("minecraft:blaze_rod", 4, 260, 80),
            new Goods("ember_crystal", 3, 480, 80), new Goods("infernite_ingot", 2, 620, 100), new Goods("sangrite_ingot", 2, 620, 100),
            new Goods("arcane_core", 1, 700, 100), new Goods("voidite_ingot", 2, 950, 170), new Goods("star_crystal", 2, 950, 170),
            new Goods("astralite_ingot", 2, 1100, 170), new Goods("minecraft:netherite_scrap", 1, 1200, 170),
            new Goods("minecraft:totem_of_undying", 1, 1800, 220), new Goods("minecraft:enchanted_golden_apple", 1, 2600, 220));

    public static List<Goods> all() {
        return ALL;
    }

    static Goods of(String item) {
        return ALL.stream().filter(each -> each.item.equals(item)).findFirst().orElse(null);
    }

    /** O que alguém daquele nível costuma achar. */
    static List<Goods> fitting(int level) {
        return ALL.stream().filter(each -> each.level <= level && each.level >= level * 0.35 - 20).toList();
    }

    static Goods find(int level, RandomSource random) {
        List<Goods> options = fitting(level);
        return options.get(random.nextInt(options.size()));
    }

    /** Nomes da tabela que não existem no jogo. Deve ser sempre vazia. */
    public static List<String> missing() {
        List<String> items = new ArrayList<>(ALL.stream().map(Goods::item).toList());
        Outfit.all().forEach(items::addAll);
        return items.stream().filter(item -> Hero.item(item).isEmpty()).toList();
    }

    public ItemStack stack() {
        return stack(count);
    }

    ItemStack stack(int units) {
        ItemStack stack = Hero.item(item);
        stack.setCount(units);
        return stack;
    }

    /** Coroas que um aventureiro paga por um lote. */
    public int offer() {
        return Math.max(1, (int) capped(item, count, price * BUYS_AT));
    }

    /** O valor de uma unidade para ele, nas trocas de item por item. */
    double unitWorth() {
        return capped(item, 1, price * BUYS_AT / count);
    }

    /** Segura uma oferta abaixo do que as lojas dos reinos cobram pelo mesmo item. */
    static double capped(String item, int units, double wanted) {
        var id = BuiltInRegistries.ITEM.getKey(Hero.item(item).getItem());
        return Arrays.stream(ShopKind.values()).flatMap(kind -> ShopStock.of(kind).sells().stream()).filter(line -> line.item().equals(id))
                .mapToDouble(line -> SHOP_SHARE * line.price() * units / line.count()).reduce(wanted, Math::min);
    }
}
