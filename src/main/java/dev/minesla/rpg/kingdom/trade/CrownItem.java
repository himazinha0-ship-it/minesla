package dev.minesla.rpg.kingdom.trade;

import dev.minesla.rpg.kingdom.Journey;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Coroas de verdade, feitas no banco para dar a alguém ou guardar em um baú. Usar devolve tudo para a carteira. */
public final class CrownItem extends Item {
    private final int value;

    public CrownItem(int value, Properties properties) {
        super(properties);
        this.value = value;
    }

    public int value() {
        return value;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            int count = player.isShiftKeyDown() ? 1 : stack.getCount();
            // Mesmo no criativo a pilha some, para as moedas não se multiplicarem.
            stack.shrink(count);
            Journey.change(server, before -> before.withCoins((long) count * value));
            server.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, player.getSoundSource(), 0.8F, 1.6F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.minesla.crown.desc", stack.getCount() * value).withStyle(ChatFormatting.GRAY));
    }
}
