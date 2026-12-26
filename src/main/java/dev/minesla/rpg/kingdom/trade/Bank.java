package dev.minesla.rpg.kingdom.trade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.network.BankPayload;
import dev.minesla.rpg.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** O banco, que nasceu em Solária e tem casa em todas as capitais. A conta é a mesma em qualquer uma. */
public final class Bank {
    /** Juros de 1% por dia do jogo, até este tanto. */
    public static final int MAX_INTEREST = 100;
    private static final int MAX_DAYS = 3650;

    private Bank() {}

    /**
     * A conta de um jogador.
     *
     * @param day dia em que os juros foram contados pela última vez
     */
    public record Account(int balance, long day) {
        public static final Account NONE = new Account(0, 0);
        public static final Codec<Account> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, Journey.MAX_COINS).fieldOf("balance").forGetter(Account::balance), Codec.LONG.fieldOf("day").forGetter(Account::day)
        ).apply(instance, Account::new));

        /** Conta os dias que passaram desde a última visita. */
        public Account on(long today) {
            long total = balance;
            for (long i = Math.min(MAX_DAYS, today - day); i > 0 && total > 0; i--) {
                total += interest(total);
            }
            return new Account((int) Math.min(Journey.MAX_COINS, total), today);
        }

        public static long interest(long balance) {
            return Math.min(MAX_INTEREST, balance / 100);
        }
    }

    public static void open(ServerPlayer player, Citizen banker) {
        Journey.change(player, before -> before.withBank(before.bank().on(Journey.today(player))));
        PacketDistributor.sendToPlayer(player, new BankPayload(banker.getId(), banker.resident().name()));
    }

    /** @param action {@code deposit}, {@code withdraw} ou {@code coins}, que troca Coroas da carteira por moedas */
    public static void act(ServerPlayer player, Citizen banker, String action, int amount) {
        open(player, banker);
        Journey journey = Journey.get(player);
        Account account = journey.bank();
        int moved = Math.min(amount, action.equals("withdraw") ? account.balance() : journey.coins());
        if (action.equals("deposit")) {
            moved = Math.min(moved, Journey.MAX_COINS - account.balance());
        } else if (action.equals("coins")) {
            // Mais que isto não cabe em um inventário.
            moved = Math.min(moved, 100_000);
        }
        if (moved <= 0) {
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1);
            return;
        }
        int total = moved;
        switch (action) {
            case "deposit" -> Journey.change(player, before -> before.withCoins(-total).withBank(new Account(account.balance() + total, account.day())));
            case "withdraw" -> Journey.change(player, before -> before.withCoins(total).withBank(new Account(account.balance() - total, account.day())));
            case "coins" -> {
                Journey.change(player, before -> before.withCoins(-total));
                CrownItem bag = ModItems.CROWN_BAG.get();
                give(player, bag, total / bag.value());
                give(player, ModItems.CROWN.get(), total % bag.value());
            }
            default -> {
                return;
            }
        }
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
        player.displayClientMessage(Component.translatable("message.minesla.bank." + action, total), true);
    }

    public static void take(ServerPlayer player, Item item, int count) {
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), count, player.inventoryMenu.getCraftSlots());
    }

    public static void give(ServerPlayer player, Item item, int count) {
        for (int left = count; left > 0; ) {
            ItemStack stack = new ItemStack(item);
            stack.setCount(Math.min(left, stack.getMaxStackSize()));
            left -= stack.getCount();
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }
}
