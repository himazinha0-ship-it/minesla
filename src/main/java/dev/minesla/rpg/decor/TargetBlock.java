package dev.minesla.rpg.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Alvo de treino: diz quantos pontos valeu o disparo, de 1 na borda a 10 no centro, e de que distância veio. */
public final class TargetBlock extends DecorBlock {
    public TargetBlock(DecorSpec spec) {
        super(spec);
    }

    /** Pontos de um disparo que acertou em {@code hit}. */
    public int score(BlockState state, BlockPos pos, Vec3 hit) {
        Vec3 center = Vec3.atLowerCornerOf(main(state, pos)).add(DecorSpec.spin(8, 15, 4, state.getValue(FACING)));
        double off = Math.max(Math.abs(hit.y - center.y), state.getValue(FACING).getAxis() == Direction.Axis.X
                ? Math.abs(hit.z - center.z) : Math.abs(hit.x - center.x));
        return Mth.clamp(10 - (int) (off / 0.44 * 10), 1, 10);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (projectile.getOwner() instanceof ServerPlayer player) {
            int score = score(state, hit.getBlockPos(), hit.getLocation());
            player.displayClientMessage(Component.translatable("message.minesla.target.hit", score, Math.round(player.position().distanceTo(hit.getLocation()))), true);
            level.playSound(null, player.blockPosition(), score >= 9 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F,
                    0.6F + score * 0.1F);
        }
    }

    /** Relógio de parede: mostra a hora do mundo. */
    public static final class Clock extends DecorBlock {
        public Clock(DecorSpec spec) {
            super(spec);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                // O dia do jogo começa às 6 horas.
                long minutes = (level.getDayTime() % 24000 * 60 / 1000 + 360) % 1440;
                player.displayClientMessage(Component.literal("%02d:%02d".formatted(minutes / 60, minutes % 60)), true);
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4F, 1.6F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
