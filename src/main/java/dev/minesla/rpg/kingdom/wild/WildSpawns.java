package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.world.KingdomBiome;
import dev.minesla.rpg.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Onde cada bicho pode nascer, além do bioma. */
public final class WildSpawns {
    /** Uma em cada tantas tentativas da serpente vale. */
    private static final int SERPENT_ODDS = 5;
    /** Lava que precisa haver para os quatro lados dela, em blocos. */
    private static final int LAKE = 3;

    private WildSpawns() {}

    public static void register(RegisterSpawnPlacementsEvent event) {
        ModEntities.WILD_ANIMALS.forEach((kind, type) -> event.register(type.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (entity, level, reason, pos, random) ->
                        kind.livesInTheNether() ? onNetherGround(level, reason, pos) : animal(level, reason, pos),
                RegisterSpawnPlacementsEvent.Operation.REPLACE));
        event.register(ModEntities.WIND_HORSE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (entity, level, reason, pos, random) -> animal(level, reason, pos), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        ModEntities.WILD_MONSTERS.forEach((kind, type) -> event.register(type.get(), kind.swimsInLava() ? SpawnPlacementTypes.IN_LAVA : SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (entity, level, reason, pos, random) -> kind.swimsInLava() ? inLava(entity, level, reason, pos, random)
                        : outsideCities(level, reason, pos) && (!kind.livesInTheNether() || onNetherGround(level, reason, pos))
                        && (!kind.onlyUnderTheSky() || !natural(reason) || level.canSeeSky(pos))
                        && (!kind.livesInForests() || !natural(reason) || level.getBrightness(LightLayer.SKY, pos) >= 8)
                        && Monster.checkMonsterSpawnRules(entity, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE));
        EstelariaSpawns.register(event);
    }

    /** Como os animais do jogo, mas também em neve, gelo compacto e na pedra dos picos. */
    static boolean animal(LevelAccessor level, MobSpawnType reason, BlockPos pos) {
        return !natural(reason) || level.getBlockState(pos.below()).is(ModTags.ANIMALS_SPAWN_ON) && level.getRawBrightness(pos, 0) > 8
                && outsideCities(level, reason, pos);
    }

    private static boolean onNetherGround(LevelAccessor level, MobSpawnType reason, BlockPos pos) {
        return !natural(reason) || level.getBlockState(pos.below()).is(ModTags.CINDARIA_SPAWN_ON) && outsideCities(level, reason, pos);
    }

    /** A lava ocupa boa parte do Nether, então a serpente recusa a maioria das vezes. Ela também não cabe em poças. */
    private static boolean inLava(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        if (!natural(reason)) {
            return true;
        }
        return random.nextInt(SERPENT_ODDS) == 0 && outsideCities(level, reason, pos) && isOpenLava(level, pos);
    }

    static boolean isOpenLava(LevelAccessor level, BlockPos pos) {
        BlockPos.MutableBlockPos top = pos.mutable();
        while (level.getFluidState(top).is(FluidTags.LAVA)) {
            top.move(Direction.UP);
        }
        return level.getBlockState(top).isAir()
                && Direction.Plane.HORIZONTAL.stream().allMatch(way -> level.getFluidState(top.relative(way, LAKE).below()).is(FluidTags.LAVA));
    }

    private static boolean outsideCities(LevelAccessor level, MobSpawnType reason, BlockPos pos) {
        if (!natural(reason)) {
            return true;
        }
        KingdomBiome biome = KingdomBiome.of(level.getBiome(pos));
        return biome == null || !biome.isCity();
    }

    static boolean natural(MobSpawnType reason) {
        return reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION;
    }
}
