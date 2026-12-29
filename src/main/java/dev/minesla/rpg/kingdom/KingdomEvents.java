package dev.minesla.rpg.kingdom;

import dev.minesla.rpg.kingdom.travel.Arrival;
import dev.minesla.rpg.MineslaConfig;
import dev.minesla.rpg.dungeon.quest.Escape;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.border.Borders;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.HomeListing;
import dev.minesla.rpg.kingdom.court.RoyalScenes;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.gateway.GateScenes;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestScenes;
import dev.minesla.rpg.kingdom.home.HouseTour;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.CityLife;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import dev.minesla.rpg.kingdom.travel.Travel;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Outpost;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.kingdom.world.Storms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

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
        CityLife.clear();
        QuestScenes.clear();
        Escape.clear();
        Travel.clear();
        RoyalScenes.clear();
        GateScenes.clear();
        Adventures.clear();
        Borders.clear();
        Festival.clear();
        LastBattle.clear();
        Residents.clear();
        Arrival.clear();
        HouseTour.clear();
        HomeListing.clear();
        CityPlan.clear();
    }

    /** Quem saiu durante uma guerra pode voltar com uma carta de paz que não serve mais. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Wars.dropLetter(player);
        }
    }

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(new QuestDef.Loader());
        event.addListener(new ShopStock.Loader());
        event.addListener(new Market.Loader());
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        CityLife.tick(level);
        Festival.tick(level);
        if (level.dimension() == Level.OVERWORLD) {
            QuestScenes.tick(level);
            QuestDungeons.tick(level);
            Travel.tick();
            HouseTour.tick();
            RoyalScenes.tick();
            Adventures.tick(level);
            Borders.tick(level);
            LastBattle.tick(level.getServer());
            Arrival.tick();
            level.players().forEach(Storms::tick);
        }
    }

    /** As cidades são dos moradores: nelas só quebra o que um jogador colocou ({@link PlayerBlocks}). {@link dev.minesla.rpg.dungeon.Arenas} faz valer. */
    public static boolean isCity(LevelAccessor access, BlockPos pos) {
        return MineslaConfig.PROTECT_CITIES.get() && isTown(access, pos);
    }

    /** Se fica em uma cidade ou posto de fronteira, com a proteção ligada ou não. */
    public static boolean isTown(LevelAccessor access, BlockPos pos) {
        if (!(access instanceof ServerLevel level)) {
            return false;
        }
        for (Site site : KingdomMap.sites(level)) {
            if (site.distance(pos.getX(), pos.getZ()) <= 2 && pos.getY() > site.y() - 12) {
                return true;
            }
        }
        for (Outpost post : KingdomMap.outposts(level)) {
            if (post.distance(pos.getX(), pos.getZ()) <= 2 && pos.getY() > post.y() - 12) {
                return true;
            }
        }
        return false;
    }

    /** Um Cavaleiro Honorário não luta sozinho dentro da cidade. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof LivingEntity attacker
                && !(attacker instanceof Citizen) && attacker != player) {
            for (Site site : KingdomMap.sites(player.serverLevel())) {
                if (site.distance(player.getBlockX(), player.getBlockZ()) == 0 && Reputation.standing(player, site.country()).atLeast(Standing.KNIGHT)) {
                    player.level().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(24)).forEach(guard -> guard.defend(attacker));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (isCity(event.getLevel(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (isCity(event.getEntity().level(), event.getEntity().blockPosition())) {
            event.setCanGrief(false);
        }
    }
}
