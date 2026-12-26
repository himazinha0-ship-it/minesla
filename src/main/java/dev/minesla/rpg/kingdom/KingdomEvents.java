package dev.minesla.rpg.kingdom;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

public final class KingdomEvents {
    /** 500.000 × 500.000 blocos, com o centro em 0, 0. */
    public static final int WORLD_SIZE = 500_000;

    private KingdomEvents() {}

    @SubscribeEvent
    public static void onServerStart(ServerAboutToStartEvent event) {
        KingdomMap.install(event.getServer());
    }

    /** Só acontece uma vez, quando o mundo é criado. Mundos que já existem não ganham borda. */
    @SubscribeEvent
    public static void onNewWorld(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && KingdomMap.of(level) != null) {
            level.getWorldBorder().setSize(WORLD_SIZE);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CityPlan.clear();
    }
}
