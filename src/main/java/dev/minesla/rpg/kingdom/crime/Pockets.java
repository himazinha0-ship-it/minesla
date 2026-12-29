package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.world.Hash;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.utility.Gadget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O que cada morador leva: a chave de casa, Coroas, coisas do ofício e, às vezes, um item utilitário. Sai da semente e do dia. */
public final class Pockets {
    /** Coisas do ofício em cada bolso, no máximo. */
    private static final int THINGS = 3;
    private static final float GADGET_CHANCE = 0.18F;

    private Pockets() {}

    /** O bolso inteiro naquele dia; {@link ItemStack#EMPTY} no lugar do que já foi levado. */
    public static List<ItemStack> of(ServerLevel level, Resident person) {
        CrimeData data = CrimeData.of(level);
        long today = CrimeData.today(level);
        List<ItemStack> all = new ArrayList<>(filled(person, data.filled(person.key(), today)));
        int gone = data.picked(person.key(), today);
        for (int i = 0; i < all.size(); i++) {
            if ((gone & 1 << i) != 0) {
                all.set(i, ItemStack.EMPTY);
            }
        }
        return all;
    }

    public static List<ItemStack> filled(Resident person, long day) {
        RandomSource random = RandomSource.create(Hash.mix(person.site().seed() + 311, person.id(), day));
        List<ItemStack> all = new ArrayList<>();
        Lot home = home(person);
        if (home != null && Locks.isEverLocked(person.site(), home)) {
            BlockPos door = home.at(CityPlan.of(person.site()), (home.width() - 1) / 2, 1, 0);
            all.add(HouseKeyItem.of(new HouseKey(person.site().key(), home.id(), person.name(), door.getX(), door.getZ())));
        }
        int coins = coins(person.job(), random);
        if (coins >= 100) {
            all.add(new ItemStack(ModItems.CROWN_BAG.get(), coins / 100));
        }
        if (coins % 100 > 0) {
            all.add(new ItemStack(ModItems.CROWN.get(), Math.min(64, coins % 100)));
        }
        List<ItemStack> things = things(person.job());
        int count = random.nextInt(THINGS + 1);
        for (int i = 0; i < count && !things.isEmpty(); i++) {
            ItemStack thing = things.remove(random.nextInt(things.size()));
            thing.setCount(1 + random.nextInt(thing.getCount()));
            all.add(thing);
        }
        if (random.nextFloat() < GADGET_CHANCE) {
            all.add(Gadget.random(random));
        }
        return all;
    }

    /** Onde a pessoa mora, ou {@code null} para quem não mora em um lote. */
    public static Lot home(Resident person) {
        if (person.job().isArmed() || person.job().staysPut() && person.job() != Job.SHOPKEEPER) {
            return null;
        }
        CityPlan plan = CityPlan.of(person.site());
        for (int i = 1; i < 12; i++) {
            BlockPos at = person.home().relative(person.facing().getOpposite(), i);
            Lot lot = plan.lotAt(at.getX(), at.getZ());
            if (lot != null) {
                return lot.landmark() == null ? lot : null;
            }
        }
        return null;
    }

    private static int coins(Job job, RandomSource random) {
        int most = switch (job) {
            case NOBLE -> 130;
            case SHOPKEEPER, BANKER, CLERK, REALTOR -> 80;
            case MAGE -> 35;
            case GUARD, SMITH, MINER, COACHMAN -> 25;
            default -> 16;
        };
        return most / 4 + random.nextInt(most - most / 4 + 1);
    }

    private static List<ItemStack> things(Job job) {
        List<ItemStack> things = new ArrayList<>();
        switch (job) {
            case SMITH -> put(things, Items.IRON_INGOT, 4, Items.COAL, 8, Items.FLINT_AND_STEEL, 1, Items.IRON_NUGGET, 12);
            case FARMER -> put(things, Items.WHEAT, 8, Items.BREAD, 3, Items.CARROT, 6, Items.WHEAT_SEEDS, 12, Items.APPLE, 3);
            case MINER -> put(things, Items.RAW_IRON, 5, Items.RAW_GOLD, 3, Items.TORCH, 12, Items.COAL, 10, Items.LAPIS_LAZULI, 5);
            case MAGE -> put(things, Items.AMETHYST_SHARD, 5, Items.BOOK, 2, Items.GLOWSTONE_DUST, 6, Items.EXPERIENCE_BOTTLE, 2, Items.ENDER_PEARL, 1);
            case HUNTER -> put(things, Items.ARROW, 16, Items.LEATHER, 4, Items.COOKED_BEEF, 3, Items.STRING, 6, Items.RABBIT_FOOT, 1);
            case NOBLE -> put(things, Items.EMERALD, 5, Items.GOLD_INGOT, 4, Items.DIAMOND, 1, Items.CLOCK, 1, Items.GOLDEN_CARROT, 3);
            case GUARD -> put(things, Items.TORCH, 8, Items.BREAD, 2, Items.IRON_INGOT, 2, Items.ARROW, 12);
            case SHOPKEEPER, CLERK, BANKER, REALTOR -> put(things, Items.EMERALD, 3, Items.PAPER, 8, Items.INK_SAC, 3, Items.GOLD_NUGGET, 12);
            case COACHMAN -> put(things, Items.LEAD, 1, Items.CARROT, 6, Items.SUGAR, 5);
            default -> put(things, Items.BREAD, 2, Items.APPLE, 2, Items.PAPER, 3, Items.GOLD_NUGGET, 6);
        }
        return things;
    }

    private static void put(List<ItemStack> into, Object... pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            into.add(new ItemStack((Item) pairs[i], (Integer) pairs[i + 1]));
        }
    }
}
