package dev.minesla.rpg.kingdom.guild;

import dev.minesla.rpg.gear.BossWeaponItem;
import dev.minesla.rpg.gear.KingdomWeaponItem;
import dev.minesla.rpg.gear.OreMaterial;
import dev.minesla.rpg.gear.WeaponItem;
import dev.minesla.rpg.gear.WeaponType;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.trade.Shop;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.network.GuildPayload;
import dev.minesla.rpg.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O que as guildas compram. As das cidades menores levam minérios e armas em qualquer quantidade, até um limite por semana, e não têm como
 * pagar por armas de boss. As da capital só compram em lotes: de 3 a 4 packs de minério, 10 armas ou uma arma de boss, até 3 de cada por semana.
 */
public final class GuildTrade {
    public static final int WEEK = 7;
    public static final int LOTS = 3;
    public static final int WEAPONS_PER_LOT = 10;
    public static final int WEAPONS_PER_WEEK = 10;
    private static final int PACK = 64;
    private static final int[] PACKS = {3, 4};

    /** Um minério barato, comum ou raro: quantos uma cidade menor compra por semana. */
    private static final int CHEAP_LIMIT = 256;
    private static final int LIMIT = 128;
    private static final int RARE_LIMIT = 64;

    /** Coroas por pack, para os minérios baratos não custarem nada nem demais. */
    private static final Map<Item, Integer> ORES = new LinkedHashMap<>();
    /** Arma pronta vale mais que as barras dela. */
    private static final double CRAFT = 1.3;
    private static final int KINGDOM_WEAPON = 120;
    private static final int[] BOSS_WEAPON = {500, 700, 1000, 1400, 1900, 2600};
    private static final int DRAGONS_DUSK = 6000;
    private static final int[] STAFF = {40, 150, 500, 1500};
    /** Presentes dos reis não se vendem. */
    private static final Set<String> GIFTS = Set.of("winter_oath", "bastion_hammer", "noon_saber", "last_secret", "masterpiece", "unasked");
    private static final Map<Item, Integer> COMMON_WEAPONS = Map.of(Items.IRON_SWORD, 5, Items.GOLDEN_SWORD, 11, Items.DIAMOND_SWORD, 60, Items.NETHERITE_SWORD, 300,
            Items.BOW, 6, Items.CROSSBOW, 9, Items.TRIDENT, 120, Items.MACE, 300);

    private GuildTrade() {}

    /** Montada na primeira consulta, porque os itens do mod são registrados depois das classes. */
    private static Map<Item, Integer> ores() {
        if (ORES.isEmpty()) {
            for (Object[] row : new Object[][] {{Items.COAL, 44}, {Items.RAW_COPPER, 42}, {Items.COPPER_INGOT, 52}, {Items.REDSTONE, 60}, {Items.LAPIS_LAZULI, 44},
                    {Items.QUARTZ, 38}, {Items.RAW_IRON, 72}, {Items.IRON_INGOT, 90}, {Items.RAW_GOLD, 290}, {Items.GOLD_INGOT, 360}, {Items.EMERALD, 600},
                    {Items.DIAMOND, 2400}}) {
                ORES.put((Item) row[0], (Integer) row[1]);
            }
            for (OreMaterial ore : OreMaterial.values()) {
                int price = switch (ore) {
                    case MITHRIL -> 700;
                    case ORICHALCUM -> 1700;
                    case SANGRITE -> 2600;
                    case INFERNITE -> 3400;
                    case ASTRALITE -> 4600;
                    case VOIDITE -> 6000;
                    case MANA_CRYSTAL -> 460;
                    case EMBER_CRYSTAL -> 1100;
                    case STAR_CRYSTAL -> 2000;
                };
                if (ore.isMetal()) {
                    ORES.put(ModItems.raw(ore), price * 4 / 5);
                }
                ORES.put(ModItems.material(ore), price);
            }
        }
        return ORES;
    }

    /** Coroas por uma unidade de minério, para conferir com as lojas. */
    public static double orePrice(Item item) {
        return ores().getOrDefault(item, 0) / (double) PACK;
    }

    private static int price(Item ore, int amount) {
        return ores().get(ore) * amount / PACK;
    }

    private static int limit(int perPack) {
        return perPack < 100 ? CHEAP_LIMIT : perPack < 2000 ? LIMIT : RARE_LIMIT;
    }

    private static int bars(WeaponType type) {
        return switch (type) {
            case DAGGER, SPEAR -> 1;
            case SWORD, KATANA -> 2;
            case GREATSWORD, SCYTHE -> 4;
            case BATTLE_AXE -> 5;
            case HAMMER -> 6;
        };
    }

    static boolean isBossWeapon(ItemStack stack) {
        return stack.getItem() instanceof BossWeaponItem || BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("archmage_eye");
    }

    /** Coroas por aquela arma, ou 0 se a guilda não a quer. Gasta, vale menos; encantada ou com nome, ninguém vende sem querer. */
    public static int weaponPrice(ItemStack stack) {
        if (stack.isEmpty() || stack.isEnchanted() || stack.has(DataComponents.CUSTOM_NAME)) {
            return 0;
        }
        double price = switch (stack.getItem()) {
            case WeaponItem weapon -> CRAFT * bars(weapon.type()) * orePrice(ModItems.material(weapon.material()));
            case BossWeaponItem weapon -> weapon == ModItems.dragonsDusk() ? DRAGONS_DUSK : BOSS_WEAPON[weapon.material().rank()];
            case KingdomWeaponItem weapon -> GIFTS.contains(BuiltInRegistries.ITEM.getKey(weapon).getPath()) ? 0 : KINGDOM_WEAPON;
            case StaffItem staff -> isBossWeapon(stack) ? BOSS_WEAPON[BOSS_WEAPON.length - 1] : STAFF[Math.min(STAFF.length - 1, staff.tier().ordinal())];
            default -> COMMON_WEAPONS.getOrDefault(stack.getItem(), 0);
        };
        double worn = stack.isDamageableItem() ? (double) stack.getDamageValue() / stack.getMaxDamage() : 0;
        return (int) (price * (1 - 0.6 * worn));
    }

    /** Armas à venda: só as de dentro do inventário. As da barra de atalhos são as que o jogador usa. */
    private static List<Integer> slots(Inventory inventory, boolean boss) {
        List<Integer> found = new ArrayList<>();
        for (int slot = Inventory.getSelectionSize(); slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (weaponPrice(stack) > 0 && isBossWeapon(stack) == boss) {
                found.add(slot);
            }
        }
        found.sort(Comparator.comparingInt(slot -> weaponPrice(inventory.getItem(slot))));
        return found;
    }

    /** As armas iguais à daquele espaço, com o mesmo preço, para a lista não repetir a mesma linha. */
    private static List<Integer> alike(Inventory inventory, int slot) {
        ItemStack stack = inventory.getItem(slot);
        return slots(inventory, isBossWeapon(stack)).stream().filter(each -> inventory.getItem(each).is(stack.getItem())
                && weaponPrice(inventory.getItem(each)) == weaponPrice(stack)).toList();
    }

    private static long week(ServerPlayer player) {
        return Journey.today(player) / WEEK;
    }

    /** Dias até a guilda voltar a comprar. */
    public static int daysLeft(ServerPlayer player) {
        return (int) (WEEK - Math.floorMod(Journey.today(player), (long) WEEK));
    }

    private static String counter(Resident clerk, String what) {
        return clerk.key() + "/" + what;
    }

    private static int left(ServerPlayer player, Resident clerk, String what, int limit) {
        return Math.max(0, limit - Journey.get(player).weekly(counter(clerk, what), week(player)));
    }

    /** Tudo o que aquele balcão compra agora, com o que o jogador tem à mão primeiro. */
    public static List<GuildPayload.Sale> sales(ServerPlayer player, Resident clerk) {
        boolean capital = clerk.site().isCapital();
        Inventory inventory = player.getInventory();
        List<GuildPayload.Sale> sales = new ArrayList<>(weapons(player, clerk, capital));
        List<GuildPayload.Sale> missing = new ArrayList<>();
        ores().forEach((ore, perPack) -> {
            String id = BuiltInRegistries.ITEM.getKey(ore).toString();
            int held = Shop.held(inventory, ore);
            int left = left(player, clerk, id, capital ? LOTS : limit(perPack));
            List<Integer> amounts = new ArrayList<>();
            if (capital) {
                for (int packs : PACKS) {
                    amounts.add(packs * PACK);
                }
            } else {
                int least = (PACK + perPack - 1) / perPack;
                int most = Math.min(held, left);
                amounts.add(least);
                if (most > least) {
                    amounts.add(most);
                }
            }
            GuildPayload.Sale sale = new GuildPayload.Sale(id, new ItemStack(ore), held, left, amounts, amounts.stream().map(amount -> price(ore, amount)).toList());
            (held > 0 ? sales : missing).add(sale);
        });
        sales.addAll(missing);
        return sales;
    }

    private static List<GuildPayload.Sale> weapons(ServerPlayer player, Resident clerk, boolean capital) {
        Inventory inventory = player.getInventory();
        List<GuildPayload.Sale> sales = new ArrayList<>();
        List<Integer> common = slots(inventory, false);
        int left = left(player, clerk, "weapons", capital ? LOTS : WEAPONS_PER_WEEK);
        if (!capital) {
            Set<Integer> listed = new HashSet<>();
            for (int slot : common) {
                if (listed.contains(slot)) {
                    continue;
                }
                ItemStack stack = inventory.getItem(slot);
                List<Integer> same = alike(inventory, slot);
                listed.addAll(same);
                int most = Math.min(same.size(), left);
                List<Integer> amounts = most > 1 ? List.of(1, most) : List.of(1);
                sales.add(new GuildPayload.Sale("slot:" + slot, stack.copyWithCount(1), same.size(), left, amounts,
                        amounts.stream().map(amount -> amount * weaponPrice(stack)).toList()));
            }
            return sales;
        }
        int lot = common.stream().limit(WEAPONS_PER_LOT).mapToInt(slot -> weaponPrice(inventory.getItem(slot))).sum();
        ItemStack icon = common.isEmpty() ? new ItemStack(Items.IRON_SWORD) : inventory.getItem(common.getFirst()).copyWithCount(1);
        sales.add(new GuildPayload.Sale("weapons", icon, common.size(), left, List.of(WEAPONS_PER_LOT), List.of(lot)));
        int bosses = left(player, clerk, "boss", LOTS);
        for (int slot : slots(inventory, true)) {
            ItemStack stack = inventory.getItem(slot);
            sales.add(new GuildPayload.Sale("slot:" + slot, stack.copyWithCount(1), 1, bosses, List.of(1), List.of(weaponPrice(stack))));
        }
        return sales;
    }

    /** Vende uma das ofertas da lista. Tudo é conferido de novo, porque a tela pode estar velha. */
    public static void sell(ServerPlayer player, Resident clerk, String id, int amount) {
        GuildPayload.Sale sale = sales(player, clerk).stream().filter(each -> each.id().equals(id)).findFirst().orElse(null);
        int offer = sale == null ? -1 : sale.amounts().indexOf(amount);
        if (offer < 0 || !sale.ready(offer, clerk.site().isCapital())) {
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1);
            return;
        }
        Inventory inventory = player.getInventory();
        String what = id;
        int used = 1;
        if (id.equals("weapons")) {
            slots(inventory, false).stream().limit(WEAPONS_PER_LOT).forEach(slot -> inventory.setItem(slot, ItemStack.EMPTY));
        } else if (id.startsWith("slot:")) {
            int slot = Integer.parseInt(id.substring(5));
            what = isBossWeapon(inventory.getItem(slot)) ? "boss" : "weapons";
            used = amount;
            alike(inventory, slot).stream().limit(amount).forEach(each -> inventory.setItem(each, ItemStack.EMPTY));
        } else {
            Shop.remove(inventory, BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), amount);
            used = clerk.site().isCapital() ? 1 : amount;
        }
        String counter = counter(clerk, what);
        int count = used;
        int paid = sale.prices().get(offer);
        Journey.change(player, before -> before.withCoins(paid).countedWeekly(counter, count, week(player)));
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
    }
}
