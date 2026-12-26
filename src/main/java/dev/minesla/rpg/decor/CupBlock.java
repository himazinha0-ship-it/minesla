package dev.minesla.rpg.decor;

import dev.minesla.rpg.kingdom.KingdomEvents;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Caneca ou taça em cima da mesa. Cheia, um clique bebe e ela fica vazia; vazia, ou com Shift, a mão livre a pega de volta. */
public final class CupBlock extends DecorBlock {
    private final @Nullable Drink drink;

    public CupBlock(DecorSpec spec) {
        super(spec);
        drink = spec.kind().equals("drink") ? Drink.valueOf(spec.id().toUpperCase(Locale.ROOT)) : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (drink == null || player.isSecondaryUseActive()) {
            return pickUp(level, pos, state, player);
        }
        if (!level.isClientSide) {
            // Nas tavernas das cidades o copo é servido de novo, e a dose é paga.
            boolean tavern = KingdomEvents.isCity(level, pos);
            if (!tavern) {
                level.setBlock(pos, Block.byItem(drink.cup()).withPropertiesOf(state), UPDATE_ALL);
            }
            if (!tavern || KegBlock.pay(player)) {
                drink.drinkFromTable(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
