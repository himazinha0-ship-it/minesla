package dev.minesla.rpg.dungeon;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Salas de boss ainda não vencidas: nelas nada quebra nem coloca blocos, só o modo criativo. */
public final class Arenas {
    /** Preenchido pelos altares carregados, só no servidor. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, AABB>> PROTECTED = new HashMap<>();

    private Arenas() {}

    static void protect(Level level, BlockPos altar, AABB area) {
        PROTECTED.computeIfAbsent(level.dimension(), key -> new HashMap<>()).put(altar.immutable(), area);
    }

    static void release(Level level, BlockPos altar) {
        Map<BlockPos, AABB> areas = PROTECTED.get(level.dimension());
        if (areas != null) {
            areas.remove(altar);
        }
    }

    public static boolean isProtected(Level level, BlockPos pos) {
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
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!event.getPlayer().isCreative() && event.getLevel() instanceof Level level && isProtected(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        boolean creative = event.getEntity() instanceof Player player && player.isCreative();
        if (!creative && event.getLevel() instanceof Level level && isProtected(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> isProtected(event.getLevel(), pos));
    }
}
