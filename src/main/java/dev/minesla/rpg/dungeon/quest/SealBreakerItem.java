package dev.minesla.rpg.dungeon.quest;

import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Abre todas as salas de uma dungeon de missão, até ela acabar. Vale para dungeons até o rank dele e só é gasto quando funciona. */
public final class SealBreakerItem extends Item {
    /** Cerca de dois terços das Coroas que a missão daquele rank paga. Não há nenhum para o rank F, que não tem dungeons. */
    private static final int[] PRICES = {0, 150, 220, 350, 570, 900, 1400};

    public SealBreakerItem(Properties properties) {
        super(properties);
    }

    public static int price(GuildRank rank) {
        return PRICES[rank.ordinal()];
    }

    public static ItemStack of(GuildRank rank) {
        ItemStack stack = ModItems.SEAL_BREAKER.toStack();
        stack.set(ModComponents.GUILD_RANK, rank.ordinal());
        return stack;
    }

    /** O do criativo e dos comandos, sem rank escolhido, serve em todas. */
    static GuildRank rank(ItemStack stack) {
        return GuildRank.values()[stack.getOrDefault(ModComponents.GUILD_RANK, GuildRank.S.ordinal())];
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer user) {
            if (!QuestDungeons.breakSeals(user, rank(stack))) {
                return InteractionResultHolder.fail(stack);
            }
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.minesla.seal_breaker.ranked", rank(stack).name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.minesla.seal_breaker.desc", rank(stack).name()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.minesla.seal_breaker.cost").withStyle(ChatFormatting.DARK_GRAY));
    }
}
