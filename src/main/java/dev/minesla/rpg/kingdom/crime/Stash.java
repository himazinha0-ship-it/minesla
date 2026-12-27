package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.kingdom.city.District;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.utility.Gadget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O que há nos móveis das casas e das lojas. Só é posto na primeira vez que alguém abre. */
final class Stash {
    /** Nada mais caro que isto fica fora do balcão. */
    private static final int CHEAP = 60;

    private Stash() {}

    static void fill(Container into, Site site, Lot lot, boolean strongbox, RandomSource random) {
        List<ItemStack> found = new ArrayList<>();
        if (lot.shop() != null) {
            List<ShopStock.Line> goods = ShopStock.of(lot.shop()).sells().stream().filter(line -> line.fits(site.country()) && line.price() <= CHEAP).toList();
            for (int i = 0; i < (strongbox ? 3 : 2) && !goods.isEmpty(); i++) {
                ShopStock.Line line = goods.get(random.nextInt(goods.size()));
                found.add(new ItemStack(BuiltInRegistries.ITEM.get(line.item()), line.count()));
            }
        } else {
            found.addAll(home(lot.district().style(), strongbox, random));
        }
        for (ItemStack stack : found) {
            int slot = random.nextInt(into.getContainerSize());
            while (!into.getItem(slot).isEmpty()) {
                slot = (slot + 1) % into.getContainerSize();
            }
            into.setItem(slot, stack);
        }
        into.setChanged();
    }

    private static List<ItemStack> home(District.Style style, boolean strongbox, RandomSource random) {
        boolean rich = style == District.Style.NOBLE || style == District.Style.PALE || style == District.Style.ARCANE;
        boolean poor = style == District.Style.POOR;
        List<ItemStack> options = new ArrayList<>(List.of(new ItemStack(Items.BREAD, 3), new ItemStack(Items.CANDLE, 4), new ItemStack(Items.STRING, 4),
                new ItemStack(Items.PAPER, 5), new ItemStack(Items.LEATHER, 3), new ItemStack(Items.APPLE, 4), new ItemStack(Items.COAL, 6),
                new ItemStack(Items.WHITE_WOOL, 3), new ItemStack(Items.GLASS_BOTTLE, 3)));
        List<ItemStack> found = new ArrayList<>();
        if (strongbox) {
            options = new ArrayList<>(List.of(new ItemStack(Items.IRON_INGOT, 4), new ItemStack(Items.GOLD_INGOT, 2), new ItemStack(Items.EMERALD, 3),
                    new ItemStack(Items.EXPERIENCE_BOTTLE, 3), new ItemStack(Items.LAPIS_LAZULI, 8), new ItemStack(Items.BOOK, 2)));
            if (rich) {
                options.addAll(List.of(new ItemStack(Items.DIAMOND, 2), new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.ENDER_PEARL, 2),
                        new ItemStack(Items.AMETHYST_SHARD, 8), new ItemStack(Items.EMERALD, 8)));
            }
            int coins = (poor ? 6 : rich ? 60 : 20) + random.nextInt(poor ? 10 : rich ? 120 : 40);
            if (coins >= 100) {
                found.add(ModItems.CROWN_BAG.toStack(coins / 100));
            }
            found.add(ModItems.CROWN.toStack(Math.clamp(coins % 100, 1, 64)));
            if (random.nextInt(rich ? 2 : 4) == 0) {
                found.add(Gadget.random(random));
            }
        }
        int count = 1 + random.nextInt(poor ? 2 : 3);
        for (int i = 0; i < count; i++) {
            ItemStack stack = options.remove(random.nextInt(options.size()));
            stack.setCount(1 + random.nextInt(stack.getCount()));
            found.add(stack);
        }
        return found;
    }
}
