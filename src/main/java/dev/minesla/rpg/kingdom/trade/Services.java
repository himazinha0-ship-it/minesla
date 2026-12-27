package dev.minesla.rpg.kingdom.trade;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Dialogue;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.SpeechPayload;
import dev.minesla.rpg.registry.ModComponents;
import java.util.Comparator;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** O que os lojistas dos reinos de fora fazem além de vender: em Cindária, consertar e reforçar; em Estelária, encantar. */
public final class Services {
    /** Coroas para consertar uma peça toda gasta. */
    private static final int FULL_REPAIR = 180;
    private static final int LEAST_REPAIR = 5;
    /** Coroas por nível que o encantamento passa a ter. */
    private static final int IMPROVE = 260;
    public static final int ENCHANT = 450;
    private static final int ENCHANT_LEVEL = 30;

    private Services() {}

    private static boolean isForge(Resident keeper) {
        return keeper.site().country() == Country.CINDARIA && (keeper.shop() == ShopKind.WEAPONS || keeper.shop() == ShopKind.ARMOR || keeper.shop() == ShopKind.TOOLS);
    }

    private static boolean isStars(Resident keeper) {
        return keeper.site().country() == Country.ESTELARIA && keeper.shop() == ShopKind.MAGIC;
    }

    /** Mostra os serviços daquele balcão. Devolve {@code false} se ele só vende. */
    public static boolean open(ServerPlayer player, Citizen keeper) {
        Resident person = keeper.resident();
        if (!isForge(person) && !isStars(person) || Reputation.isWanted(player, person.site().country())) {
            return false;
        }
        int coins = Journey.get(player).coins();
        ItemStack held = player.getMainHandItem();
        Dialogue dialogue = new Dialogue(keeper, person.shop().displayName(), Component.translatable("talk.minesla.service." + person.site().country().id()));
        dialogue.choice("shop", "", Component.translatable("service.minesla.shop"));
        if (isForge(person)) {
            int repair = repairPrice(held);
            dialogue.choice("repair", "", repair == 0 ? Component.translatable("service.minesla.repair.none")
                    : Component.translatable("service.minesla.repair", held.getHoverName(), repair), repair > 0 && coins >= repair);
            Holder<Enchantment> best = improvable(held);
            int price = best == null ? 0 : improvePrice(held, best);
            dialogue.choice("improve", "", best == null ? Component.translatable("service.minesla.improve.none") : Component.translatable("service.minesla.improve",
                    held.getHoverName(), Enchantment.getFullname(best, held.getEnchantmentLevel(best) + 1), price), best != null && coins >= price);
        } else {
            boolean able = enchantable(held);
            dialogue.choice("enchant", "", able ? Component.translatable("service.minesla.enchant", held.getHoverName(), ENCHANT)
                    : Component.translatable("service.minesla.enchant.none"), able && coins >= ENCHANT);
        }
        dialogue.open(player);
        return true;
    }

    /** Um pedido vindo da conversa. Tudo é conferido de novo, porque a mão pode ter mudado. Devolve se era um serviço. */
    public static boolean act(ServerPlayer player, Citizen keeper, String action) {
        Resident person = keeper.resident();
        ItemStack held = player.getMainHandItem();
        if (Reputation.isWanted(player, person.site().country())) {
            return false;
        }
        boolean done;
        switch (action) {
            case "shop" -> {
                Shop.browse(player, keeper);
                return true;
            }
            case "repair" -> done = isForge(person) && repairPrice(held) > 0 && pay(player, keeper, repairPrice(held)) && repair(held);
            case "improve" -> {
                Holder<Enchantment> best = isForge(person) ? improvable(held) : null;
                done = best != null && pay(player, keeper, improvePrice(held, best)) && improve(held, best);
            }
            case "enchant" -> done = isStars(person) && enchantable(held) && pay(player, keeper, ENCHANT) && enchant(player, held);
            default -> {
                return false;
            }
        }
        if (done) {
            SpeechPayload.say(keeper, Component.translatable("service.minesla.done"));
            player.playNotifySound(action.equals("enchant") ? SoundEvents.ENCHANTMENT_TABLE_USE : SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7F, 1);
        }
        open(player, keeper);
        return true;
    }

    private static boolean pay(ServerPlayer player, Citizen keeper, int price) {
        if (Journey.get(player).coins() < price) {
            SpeechPayload.say(keeper, Component.translatable("service.minesla.poor"));
            return false;
        }
        Journey.change(player, before -> before.withCoins(-price));
        return true;
    }

    /** Coroas para o conserto, ou 0 se não há o que consertar. */
    public static int repairPrice(ItemStack stack) {
        return !stack.isDamaged() ? 0 : Math.max(LEAST_REPAIR, FULL_REPAIR * stack.getDamageValue() / stack.getMaxDamage());
    }

    public static boolean repair(ItemStack stack) {
        stack.setDamageValue(0);
        return true;
    }

    /** O encantamento mais alto da peça que ainda pode passar um nível do máximo. {@code null} se ela já foi reforçada ou não tem nenhum. */
    public static Holder<Enchantment> improvable(ItemStack stack) {
        if (stack.getCount() != 1 || !stack.isDamageableItem() || stack.has(ModComponents.TEMPERED)) {
            return null;
        }
        ItemEnchantments worn = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        // Os de nível único, como Remendo, não ganham nada com mais um.
        return worn.keySet().stream().filter(each -> each.value().getMaxLevel() > 1 && !each.is(EnchantmentTags.CURSE) && worn.getLevel(each) <= each.value().getMaxLevel())
                .max(Comparator.comparingInt((Holder<Enchantment> each) -> worn.getLevel(each)).thenComparing(Holder::getRegisteredName)).orElse(null);
    }

    private static int improvePrice(ItemStack stack, Holder<Enchantment> best) {
        return IMPROVE * (stack.getEnchantmentLevel(best) + 1);
    }

    public static boolean improve(ItemStack stack, Holder<Enchantment> best) {
        int level = stack.getEnchantmentLevel(best) + 1;
        EnchantmentHelper.updateEnchantments(stack, worn -> worn.set(best, level));
        stack.set(ModComponents.TEMPERED, true);
        return true;
    }

    /** Livros ficam de fora: eles virariam outro item. */
    private static boolean enchantable(ItemStack stack) {
        return stack.isEnchantable() && stack.isDamageableItem();
    }

    /** Como a mesa de encantamentos no nível 30, sem gastar experiência. */
    private static boolean enchant(ServerPlayer player, ItemStack stack) {
        RandomSource random = player.getRandom();
        var choices = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(EnchantmentTags.IN_ENCHANTING_TABLE);
        EnchantmentHelper.enchantItem(random, stack, ENCHANT_LEVEL, choices.stream());
        return true;
    }
}
