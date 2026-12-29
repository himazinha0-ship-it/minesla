package dev.minesla.rpg.backpack;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/** Mochila. Os itens ficam no próprio item, então a melhoria na bancada de ferraria não perde nada. */
public final class BackpackItem extends Item {
    private static final int SHOWN = 5;
    /** Uma mochila largada no chão dura uma hora, em vez de cinco minutos. */
    private static final int LIFESPAN = 72000;

    private final int rows;

    public BackpackItem(int rows, Properties properties) {
        super(properties.stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
        this.rows = rows;
    }

    public int rows() {
        return rows;
    }

    static ItemContainerContents contents(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
    }

    /** Abre a mochila que está neste espaço do inventário do jogador. */
    public static void open(ServerPlayer player, int slot) {
        ItemStack stack = player.getInventory().getItem(slot);
        if (stack.getItem() instanceof BackpackItem backpack && player.isAlive() && !player.isSpectator()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new BackpackMenu(id, inventory, slot, backpack.rows),
                    stack.getHoverName()), buffer -> buffer.writeVarInt(slot).writeVarInt(backpack.rows));
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), player.getSoundSource(), 0.8F, 0.9F);
        }
    }

    /** Os espaços do inventário que têm uma mochila, na ordem das setas. */
    public static List<Integer> slots(Inventory inventory) {
        return IntStream.range(0, inventory.getContainerSize()).filter(slot -> inventory.getItem(slot).getItem() instanceof BackpackItem).boxed().toList();
    }

    /** Troca a mochila aberta por outra sem fechar a tela. O item preso no cursor vai junto, para passar de uma para a outra. */
    static void switchTo(ServerPlayer player, int slot) {
        ItemStack carried = player.containerMenu.getCarried();
        player.containerMenu.setCarried(ItemStack.EMPTY);
        // Sem avisar o cliente: se a tela fechasse, o mouse voltaria para o centro.
        player.doCloseContainer();
        open(player, slot);
        player.containerMenu.setCarried(carried);
        player.containerMenu.broadcastChanges();
    }

    /** Pela tecla: a da mão primeiro, depois a primeira do inventário. */
    public static void openAny(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        if (player.containerMenu != player.inventoryMenu) {
            return;
        }
        if (inventory.getSelected().getItem() instanceof BackpackItem) {
            open(player, inventory.selected);
            return;
        }
        List<Integer> slots = slots(inventory);
        if (slots.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.minesla.backpack.none"), true);
        } else {
            open(player, slots.getFirst());
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) {
            open(server, hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    /** Nada de mochila dentro de mochila, caixa de shulker ou trouxa. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    /** Queimada ou explodida no chão, ela solta o que tinha dentro. */
    @Override
    public void onDestroyed(ItemEntity entity) {
        ItemContainerContents contents = entity.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        if (contents != null) {
            ItemUtils.onContainerDestroyed(entity, contents.nonEmptyItemsCopy());
        }
    }

    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return LIFESPAN;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        List<ItemStack> items = contents(stack).nonEmptyStream().toList();
        tooltip.add(Component.translatable("tooltip.minesla.backpack.space", items.size(), rows * 9).withStyle(ChatFormatting.GRAY));
        items.stream().limit(SHOWN).forEach(item -> tooltip.add(
                Component.translatable("container.shulkerBox.itemCount", item.getHoverName(), item.getCount()).withStyle(ChatFormatting.DARK_GRAY)));
        if (items.size() > SHOWN) {
            tooltip.add(Component.translatable("container.shulkerBox.more", items.size() - SHOWN).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }
}
