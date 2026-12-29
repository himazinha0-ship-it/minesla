package dev.minesla.rpg.dungeon;

import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.finale.Arena;
import dev.minesla.rpg.kingdom.KingdomEvents;
import dev.minesla.rpg.kingdom.PlayerBlocks;
import dev.minesla.rpg.kingdom.court.LordHouses;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Salas ainda não vencidas, de boss ou de mobs: nelas nada quebra nem coloca blocos, só o modo criativo. Nas cidades, vale {@link PlayerBlocks}. */
public final class Arenas {
    /** Preenchido pelos altares e selos carregados, só no servidor. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, AABB>> PROTECTED = new HashMap<>();

    /** Salas de mobs trancadas neste momento. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, SealBlockEntity>> LOCKED = new HashMap<>();

    private Arenas() {}

    static void protect(Level level, BlockPos altar, AABB area) {
        PROTECTED.computeIfAbsent(level.dimension(), key -> new HashMap<>()).put(altar.immutable(), area);
    }

    static void lock(Level level, BlockPos pos, SealBlockEntity seal) {
        LOCKED.computeIfAbsent(level.dimension(), key -> new HashMap<>()).put(pos.immutable(), seal);
    }

    static void unlock(Level level, BlockPos pos) {
        LOCKED.getOrDefault(level.dimension(), new HashMap<>()).remove(pos);
    }

    static List<SealBlockEntity> lockedAround(Level level, BlockPos pos) {
        return LOCKED.getOrDefault(level.dimension(), Map.of()).values().stream()
                .filter(seal -> seal.getBlockPos().distManhattan(pos) < 32).toList();
    }

    static void release(Level level, BlockPos altar) {
        Map<BlockPos, AABB> areas = PROTECTED.get(level.dimension());
        if (areas != null) {
            areas.remove(altar);
        }
        unlock(level, altar);
    }

    public static boolean isProtected(Level level, BlockPos pos) {
        return KingdomEvents.isCity(level, pos) || isSealed(level, pos);
    }

    /** Onde nem o que é do jogador se mexe: a arena final, as dungeons das missões e as salas em luta. */
    private static boolean isSealed(Level level, BlockPos pos) {
        if (level.dimension() == Arena.DIMENSION || level instanceof ServerLevel server && QuestDungeons.isInside(server, pos)) {
            return true;
        }
        Map<BlockPos, AABB> areas = PROTECTED.get(level.dimension());
        if (areas == null || areas.isEmpty()) {
            return false;
        }
        for (AABB area : areas.values()) {
            if (area.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) {
                return true;
            }
        }
        return false;
    }

    /** Um servidor integrado pode fechar um mundo e abrir outro sem reiniciar o jogo. */
    public static void clear() {
        PROTECTED.clear();
        LOCKED.clear();
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        boolean allowed = event.getPlayer().isCreative() || event.getPlayer() instanceof ServerPlayer player && LordHouses.isOwner(player, event.getPos());
        if (allowed || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (isSealed(level, event.getPos())) {
            event.setCanceled(true);
        } else if (KingdomEvents.isCity(level, event.getPos()) && !(event.getPlayer() instanceof ServerPlayer player && PlayerBlocks.canBreak(player, event.getPos()))) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("message.minesla.city.break").withStyle(ChatFormatting.YELLOW), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBroken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PlayerBlocks.forget(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer player = event.getEntity() instanceof ServerPlayer found ? found : null;
        for (BlockSnapshot change : PlayerBlocks.changes(event)) {
            BlockPos pos = change.getPos();
            if (player != null && (player.isCreative() || LordHouses.isOwner(player, pos))) {
                continue;
            }
            if (isSealed(level, pos)) {
                event.setCanceled(true);
                return;
            }
            if (KingdomEvents.isCity(level, pos) && (player == null || !PlayerBlocks.canPlace(player, pos, change.getState(), level.getBlockState(pos)))) {
                event.setCanceled(true);
                if (player != null) {
                    player.displayClientMessage(Component.translatable("message.minesla.city.place").withStyle(ChatFormatting.YELLOW), true);
                }
                return;
            }
        }
    }

    /** Só depois que ninguém recusou. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player && event.getLevel() instanceof ServerLevel level) {
            PlayerBlocks.changes(event).stream().filter(change -> change.getState().canBeReplaced()).forEach(change -> PlayerBlocks.mark(level, change.getPos()));
        }
    }

    /** Pérola e fruta do coro não servem de saída de uma sala trancada. */
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        boolean escape = event instanceof EntityTeleportEvent.EnderPearl || event instanceof EntityTeleportEvent.ChorusFruit;
        if (escape && event.getEntity() instanceof Player player && !player.isCreative()) {
            boolean leaving = lockedAround(player.level(), player.blockPosition()).stream()
                    .anyMatch(seal -> seal.contains(player.position()) && !seal.contains(event.getTarget()));
            if (leaving) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> isProtected(event.getLevel(), pos));
    }
}
