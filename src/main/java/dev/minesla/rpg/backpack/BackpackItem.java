package dev.minesla.rpg.backpack;

import dev.minesla.rpg.registry.ModComponents;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Mochila. O item leva só o número dela, que a melhoria na bancada de ferraria mantém; o conteúdo fica em {@link Backpacks}. */
public final class BackpackItem extends Item {
    /** Uma mochila largada no chão dura uma hora, em vez de cinco minutos. */
    private static final int LIFESPAN = 72000;

    private final int rows;
    private final int chips;

    public BackpackItem(int rows, int chips, Properties properties) {
        super(properties.stacksTo(1));
        this.rows = rows;
        this.chips = chips;
    }

    /** Quantos chips cabem. */
    public int chips() {
        return chips;
    }

    public int rows() {
        return rows;
    }

    /** Abre a mochila que está neste espaço do inventário do jogador. */
    public static void open(ServerPlayer player, int slot) {
        open(player, slot, true);
    }

    private static void open(ServerPlayer player, int slot, boolean fresh) {
        ItemStack stack = player.getInventory().getItem(slot);
        if (!(stack.getItem() instanceof BackpackItem) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Backpack backpack = Backpacks.get(player.server, stack);
        BackpackMenu.Opening opening = BackpackMenu.Opening.of(backpack, slot, fresh);
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new BackpackMenu(id, inventory, opening, backpack), stack.getHoverName()),
                buffer -> BackpackMenu.Opening.STREAM_CODEC.encode(buffer, opening));
        if (fresh) {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), player.getSoundSource(), 0.8F, 0.9F);
        }
    }

    /** Os espaços do inventário que têm uma mochila, na ordem das setas. */
    public static List<Integer> slots(Inventory inventory) {
        return IntStream.range(0, inventory.getContainerSize()).filter(slot -> inventory.getItem(slot).getItem() instanceof BackpackItem).boxed().toList();
    }

    /** Troca a mochila aberta por outra sem fechar a tela. O item preso no cursor vai junto, para passar de uma para a outra. */
    static void switchTo(ServerPlayer player, int slot) {
        replace(player, slot, true);
    }

    /** Abre de novo a mesma mochila, porque um chip mudou o tamanho dela ou outra aba foi escolhida. */
    static void reopen(ServerPlayer player, int slot) {
        replace(player, slot, false);
    }

    private static void replace(ServerPlayer player, int slot, boolean fresh) {
        ItemStack carried = player.containerMenu.getCarried();
        player.containerMenu.setCarried(ItemStack.EMPTY);
        // Sem avisar o cliente: se a tela fechasse, o mouse voltaria para o centro.
        player.doCloseContainer();
        open(player, slot, fresh);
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
        if (entity.level() instanceof ServerLevel level) {
            ItemStack stack = entity.getItem();
            List<ItemStack> spilled = Backpacks.get(level.getServer(), stack).spill();
            Backpacks.of(level.getServer()).forget(stack);
            ItemUtils.onContainerDestroyed(entity, spilled);
        }
    }

    /** Com chips, ela pode guardar dezenas de milhares de itens; soltar tudo travaria o jogo, então fogo e explosões não a destroem. */
    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        BackpackSummary summary = stack.get(ModComponents.BACKPACK_SUMMARY);
        return (summary == null || !summary.upgraded()) && super.canBeHurtBy(stack, source);
    }

    /** O resumo muda enquanto ela está na mão; sem isto, o braço balançaria a cada item guardado. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, after);
    }

    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return LIFESPAN;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BackpackSummary summary = stack.getOrDefault(ModComponents.BACKPACK_SUMMARY, new BackpackSummary(0, rows * 9, false, List.of()));
        tooltip.add(Component.translatable("tooltip.minesla.backpack.space", summary.used(), summary.size()).withStyle(ChatFormatting.GRAY));
        summary.lines().forEach(line -> tooltip.add(
                Component.translatable("container.shulkerBox.itemCount", line.name(), line.count()).withStyle(ChatFormatting.DARK_GRAY)));
        if (summary.used() > summary.lines().size()) {
            tooltip.add(Component.translatable("container.shulkerBox.more", summary.used() - summary.lines().size())
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        tooltip.add(Component.translatable("tooltip.minesla.backpack.chips", chips).withStyle(ChatFormatting.DARK_AQUA));
    }
}
