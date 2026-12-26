package dev.minesla.rpg.kingdom.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Os raios de Trovália. São só luz e som: não ferem ninguém nem põem fogo. Caem no ponto mais alto da região sorteada. */
public final class Storms {
    private static final int NEAR = 24;
    private static final int FAR = 100;

    private Storms() {}

    public static void tick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        // Em média, um raio a cada 10 segundos por jogador.
        if (level.dimension() != Level.OVERWORLD || level.random.nextInt(200) != 0
                || Country.at(player.getX(), player.getZ()) != Country.TROVALIA || !Weather.storm(Country.TROVALIA, level.getDayTime())) {
            return;
        }
        BlockPos target = target(level, player, level.random);
        var bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (target != null && bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(target));
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static BlockPos target(ServerLevel level, ServerPlayer player, RandomSource random) {
        BlockPos best = null;
        for (int i = 0; i < 8; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double away = NEAR + random.nextDouble() * (FAR - NEAR);
            BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * away, 0, player.getZ() + Math.sin(angle) * away);
            if (level.hasChunkAt(column)) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
                if (best == null || top.getY() > best.getY()) {
                    best = top;
                }
            }
        }
        return best;
    }
}
