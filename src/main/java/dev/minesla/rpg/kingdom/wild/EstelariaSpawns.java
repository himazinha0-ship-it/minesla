package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Onde nascem os bichos de Estelária: na superfície das ilhas de fora do End, que não tem luz do céu para conferir. */
final class EstelariaSpawns {
    /** Uma em cada tantas tentativas; o peso no bioma já é o menor possível. */
    private static final int WHALE_ODDS = 3;

    private EstelariaSpawns() {}

    static void register(RegisterSpawnPlacementsEvent event) {
        register(event, ModEntities.WILD_ANIMALS.get(WildKind.DRIFTING_JELLYFISH).get(), (type, level, reason, pos, random) ->
                !WildSpawns.natural(reason) || isOuterIsland(level, reason, pos));
        register(event, ModEntities.WILD_MONSTERS.get(WildKind.ECLIPSE_HUNTER).get(), (type, level, reason, pos, random) ->
                isOuterIsland(level, reason, pos) && Monster.checkMonsterSpawnRules(type, level, reason, pos, random));
        register(event, ModEntities.WILD_MONSTERS.get(WildKind.STAR_WHALE).get(), (type, level, reason, pos, random) ->
                isOuterIsland(level, reason, pos) && (!WildSpawns.natural(reason) || random.nextInt(WHALE_ODDS) == 0)
                        && Monster.checkMonsterSpawnRules(type, level, reason, pos, random));
    }

    private static <T extends Mob> void register(RegisterSpawnPlacementsEvent event, EntityType<T> type, SpawnPlacements.SpawnPredicate<T> rule) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING, rule, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static boolean isOuterIsland(ServerLevelAccessor level, MobSpawnType reason, BlockPos pos) {
        return !WildSpawns.natural(reason) || level.getBlockState(pos.below()).is(Blocks.END_STONE)
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY()
                && !Sky.isInKingdom(level.getLevel(), pos.getX(), pos.getZ());
    }
}
