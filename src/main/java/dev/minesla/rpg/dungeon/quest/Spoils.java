package dev.minesla.rpg.dungeon.quest;

import dev.minesla.rpg.registry.ModAttachments;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

/**
 * O saque de uma dungeon de missão, em uma tela de baú. Ele é gravado no jogador antes de a tela abrir e a cada clique, então não se
 * perde se a tela for fechada, se o jogo cair ou se o jogador morrer: o que sobrar continua guardado.
 */
public final class Spoils {
    private static final int SIZE = 54;

    private Spoils() {}

    public static List<ItemStack> of(ServerPlayer player) {
        return player.getData(ModAttachments.SPOILS);
    }

    /** Guarda os itens, juntando as pilhas iguais. */
    public static void add(ServerPlayer player, Collection<ItemStack> items) {
        List<ItemStack> all = new ArrayList<>(of(player).stream().map(ItemStack::copy).toList());
        for (ItemStack item : items) {
            ItemStack left = item.copy();
            for (ItemStack each : all) {
                if (ItemStack.isSameItemSameComponents(each, left)) {
                    int moved = Math.min(left.getCount(), each.getMaxStackSize() - each.getCount());
                    each.grow(moved);
                    left.shrink(moved);
                }
            }
            while (!left.isEmpty()) {
                all.add(left.split(left.getMaxStackSize()));
            }
        }
        player.setData(ModAttachments.SPOILS, List.copyOf(all));
    }

    /** Abre a tela. O que não couber nela aparece quando ela for aberta de novo. */
    public static void open(ServerPlayer player, Component title) {
        List<ItemStack> items = of(player);
        if (items.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.minesla.spoils.none"), true);
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> ChestMenu.sixRows(id, inventory, new Box(player, items)), title));
        player.playNotifySound(SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 0.6F, 1);
    }

    /** Avisa que há saque guardado, com um botão no chat. */
    static void remind(ServerPlayer player) {
        if (!of(player).isEmpty()) {
            Component button = Component.translatable("message.minesla.spoils.open").withStyle(style -> style.withColor(ChatFormatting.GREEN)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + QuestDungeons.COMMAND)));
            player.sendSystemMessage(Component.translatable("message.minesla.spoils.left").append(" ").append(button));
        }
    }

    private static final class Box extends SimpleContainer {
        private final ServerPlayer player;
        private final List<ItemStack> overflow;
        private final boolean ready;

        private Box(ServerPlayer player, List<ItemStack> items) {
            super(SIZE);
            this.player = player;
            for (int i = 0; i < Math.min(SIZE, items.size()); i++) {
                setItem(i, items.get(i).copy());
            }
            overflow = items.size() > SIZE ? List.copyOf(items.subList(SIZE, items.size())) : List.of();
            ready = true;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            // Enquanto a tela é montada nada pode ser gravado.
            if (ready) {
                List<ItemStack> left = new ArrayList<>();
                getItems().stream().filter(stack -> !stack.isEmpty()).forEach(stack -> left.add(stack.copy()));
                left.addAll(overflow);
                player.setData(ModAttachments.SPOILS, List.copyOf(left));
            }
        }

        @Override
        public void stopOpen(Player closer) {
            setChanged();
            remind(player);
        }
    }
}
