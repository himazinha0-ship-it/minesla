package dev.minesla.rpg.kingdom.gateway;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Plazas;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Isles;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Para onde levam os portais que tocam Cindária e Estelária. */
public final class Gateways {
    private static final int COOLDOWN = 60;

    private Gateways() {}

    /**
     * Um portal do Nether que cairia dentro de Cindária sai na praça dela, e os da praça devolvem cada um ao portal por onde entrou.
     * {@code null} deixa o jogo decidir.
     */
    public static DimensionTransition nether(ServerLevel from, Entity entity, BlockPos portal) {
        ServerLevel nether = from.getServer().getLevel(Level.NETHER);
        Site site = nether == null ? null : KingdomMap.lone(nether);
        if (site == null) {
            return null;
        }
        if (from != nether) {
            double scale = DimensionType.getTeleportationScale(from.dimensionType(), nether.dimensionType());
            if (site.distance((int) (entity.getX() * scale), (int) (entity.getZ() * scale)) > Site.MARGIN + 8) {
                return null;
            }
            if (entity instanceof ServerPlayer player) {
                player.setData(ModAttachments.NETHER_DOOR, GlobalPos.of(from.dimension(), portal.immutable()));
            }
            return to(nether, Plazas.netherArrival(site), Direction.EAST.toYRot());
        }
        GlobalPos door = site.distance(portal.getX(), portal.getZ()) == 0 && entity instanceof ServerPlayer player
                ? player.getExistingData(ModAttachments.NETHER_DOOR).orElse(null) : null;
        ServerLevel home = door == null ? null : from.getServer().getLevel(door.dimension());
        return home != null && home.getBlockState(door.pos()).is(Blocks.NETHER_PORTAL) ? to(home, door.pos(), entity.getYRot()) : null;
    }

    /** O portal do End leva à ilha de entrada, e não à plataforma do jogo, que ficaria dentro da cidade. */
    public static DimensionTransition end(ServerLevel from, Entity entity) {
        ServerLevel end = from.getServer().getLevel(Level.END);
        Site site = end == null || from == end ? null : KingdomMap.lone(end);
        return site == null ? null : to(end, Isles.arrival(site), Direction.NORTH.toYRot());
    }

    private static DimensionTransition to(ServerLevel level, BlockPos spot, float yaw) {
        return new DimensionTransition(level, spot.getBottomCenter(), Vec3.ZERO, yaw, 0,
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** Alguém tocou um portal de estrelas. */
    static void cross(ServerLevel level, ServerPlayer player, BlockPos pos) {
        Site site = KingdomMap.lone(level);
        if (site == null || site.country() != Country.ESTELARIA || player.isOnPortalCooldown() || player.isPassenger()) {
            return;
        }
        player.setPortalCooldown(COOLDOWN);
        if (site.distance(pos.getX(), pos.getZ()) > 0) {
            jump(level, player, Isles.arrival(site), Direction.NORTH);
            return;
        }
        if (!player.isCreative() && !Reputation.standing(player, Country.ESTELARIA).atLeast(Standing.FRIEND)) {
            player.displayClientMessage(Component.translatable("message.minesla.star_gate_closed"), true);
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, 0.6F);
            return;
        }
        BlockPos middle = CityPlan.of(site).portalSquare();
        Direction side = Direction.getNearest(pos.getX() - middle.getX(), 0, pos.getZ() - middle.getZ());
        BlockPos landing = KingdomMap.of(level).landing(level, side);
        jump(level, player, landing.relative(side.getOpposite(), 4).above(), side.getOpposite());
    }

    private static void jump(ServerLevel level, ServerPlayer player, BlockPos spot, Direction facing) {
        // O destino carrega antes, para ninguém cair no vazio.
        ChunkPos.rangeClosed(new ChunkPos(spot), 1).forEach(at -> level.getChunk(at.x, at.z));
        Vec3 at = spot.getBottomCenter();
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1.2F);
        player.teleportTo(level, at.x, at.y, at.z, facing.toYRot(), 0);
        player.fallDistance = 0;
        level.playSound(null, spot, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1.2F);
    }
}
