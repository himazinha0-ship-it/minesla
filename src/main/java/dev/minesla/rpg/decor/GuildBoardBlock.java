package dev.minesla.rpg.decor;

import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Talk;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Quadro de missões: mostra as ofertas do balcão mais perto, como se o jogador falasse com quem atende. */
public final class GuildBoardBlock extends DecorBlock {
    private static final double DESK_RANGE = 24;
    private static final double REACH = 8;
    /** O último quadro que cada jogador abriu. */
    private static final Map<Player, BlockPos> OPENED = new WeakHashMap<>();

    public GuildBoardBlock(DecorSpec spec) {
        super(spec);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            level.getEntitiesOfClass(Citizen.class, new AABB(pos).inflate(DESK_RANGE),
                            citizen -> citizen.resident() != null && citizen.resident().job() == Job.CLERK).stream()
                    .min(Comparator.comparingDouble(citizen -> citizen.distanceToSqr(pos.getCenter()))).ifPresentOrElse(clerk -> {
                        OPENED.put(player, pos);
                        Talk.board(server, clerk);
                    }, () -> player.displayClientMessage(Component.translatable("message.minesla.board.none"), true));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Se o jogador ainda está diante do quadro com que pediu as missões desse balcão. */
    public static boolean isAt(Player player, Citizen clerk) {
        BlockPos pos = OPENED.get(player);
        return pos != null && player.level().getBlockState(pos).getBlock() instanceof GuildBoardBlock && player.distanceToSqr(pos.getCenter()) <= REACH * REACH
                && clerk.distanceToSqr(pos.getCenter()) <= DESK_RANGE * DESK_RANGE * 3;
    }
}
