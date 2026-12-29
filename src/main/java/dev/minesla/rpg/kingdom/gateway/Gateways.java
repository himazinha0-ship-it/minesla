package dev.minesla.rpg.kingdom.gateway;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Plazas;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Isles;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.kingdom.travel.Arrival;
import dev.minesla.rpg.network.GatewayPayload;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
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
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Para onde levam os portais que tocam Cindária e Estelária. */
public final class Gateways {
    private static final int COOLDOWN = 60;
    /** A ação da tela dos portais de Cindária e a escolha que volta ao portal de entrada. */
    public static final String ACTION = "gateway";
    public static final String HOME = "home";
    /** Ticks sem encostar no portal para ele perguntar de novo. */
    private static final int AWAY = 10;
    private static final double REACH = 8;
    private static final Map<ServerPlayer, Touch> TOUCHES = new WeakHashMap<>();

    private record Touch(BlockPos pos, int tick) {}

    private Gateways() {}

    /**
     * Um portal do Nether que cairia dentro de Cindária sai na praça dela. {@code null} deixa o jogo decidir. Na volta, os da cidade
     * perguntam antes, em {@link #touch}.
     */
    public static DimensionTransition nether(ServerLevel from, Entity entity, BlockPos portal) {
        ServerLevel nether = from.getServer().getLevel(Level.NETHER);
        Site site = nether == null ? null : KingdomMap.lone(nether);
        if (site == null || from == nether) {
            return null;
        }
        double scale = DimensionType.getTeleportationScale(from.dimensionType(), nether.dimensionType());
        if (site.distance((int) (entity.getX() * scale), (int) (entity.getZ() * scale)) > Site.MARGIN + 8) {
            return null;
        }
        if (entity instanceof ServerPlayer player) {
            player.setData(ModAttachments.NETHER_DOOR, GlobalPos.of(from.dimension(), portal.immutable()));
        }
        return to(nether, Plazas.netherArrival(site), Direction.EAST.toYRot());
    }

    /**
     * Um jogador encostou em um portal do Nether dentro de Cindária: em vez de o jogo escolher um lugar, abre a tela para ele escolher o reino.
     *
     * @return se o portal é desses, e o jogo não deve levar ninguém
     */
    public static boolean touch(ServerLevel level, Entity entity, BlockPos pos) {
        ServerPlayer player = entity instanceof ServerPlayer self ? self : entity.getFirstPassenger() instanceof ServerPlayer rider ? rider : null;
        if (player == null || level.dimension() != Level.NETHER) {
            return false;
        }
        Site site = KingdomMap.lone(level);
        if (site == null || site.distance(pos.getX(), pos.getZ()) > 0) {
            return false;
        }
        Touch last = TOUCHES.put(player, new Touch(pos.immutable(), player.tickCount));
        // Quem fecha a tela sem escolher precisa sair do portal e entrar de novo, senão ela reabriria sem parar.
        if ((last == null || player.tickCount - last.tick > AWAY) && !Arrival.isPending(player)) {
            PacketDistributor.sendToPlayer(player, new GatewayPayload(capitals(player), home(player) != null));
        }
        return true;
    }

    private static List<Site> capitals(ServerPlayer player) {
        return KingdomMap.sites(player.server.overworld()).stream().filter(Site::isCapital).toList();
    }

    /** O portal por onde o jogador entrou em Cindária, se ainda estiver aceso. */
    private static @Nullable GlobalPos home(ServerPlayer player) {
        GlobalPos door = player.getExistingData(ModAttachments.NETHER_DOOR).orElse(null);
        ServerLevel level = door == null ? null : player.server.getLevel(door.dimension());
        return level != null && level.getBlockState(door.pos()).is(Blocks.NETHER_PORTAL) ? door : null;
    }

    /**
     * A escolha feita na tela: o reino, ou {@link #HOME}. Só vale perto do portal tocado.
     *
     * @return se a ação era de um portal
     */
    public static boolean act(ServerPlayer player, String action, String detail) {
        if (!action.equals(ACTION)) {
            return false;
        }
        Touch touch = TOUCHES.get(player);
        if (touch == null || player.level().dimension() != Level.NETHER || !player.isAlive() || Arrival.isPending(player)
                || !touch.pos.closerToCenterThan(player.position(), REACH)) {
            return true;
        }
        if (detail.equals(HOME)) {
            GlobalPos door = home(player);
            if (door != null) {
                player.stopRiding();
                player.setPortalCooldown();
                player.changeDimension(to(player.server.getLevel(door.dimension()), door.pos(), player.getYRot()));
            }
            return true;
        }
        capitals(player).stream().filter(site -> site.country().id().equals(detail)).findFirst().ifPresent(site -> {
            player.playNotifySound(SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.25F, 1);
            // O castelo fica ao norte da praça central.
            Arrival.go(player, player.server.overworld(), center(site).getBottomCenter(), Direction.NORTH.toYRot(), site);
        });
        return true;
    }

    /** O meio da praça central da capital. */
    public static BlockPos center(Site capital) {
        return CityPlan.of(capital).floor(capital.x(), capital.z()).above();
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
