package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.world.KingdomTerrain.Spot;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Trovália: campos altos marcados por raios, pedra clara e cobre à mostra. */
final class TrovaliaTerrain implements KingdomTerrain.Land {
    @Override
    public void column(Spot s, KingdomBiome biome) {
        boolean stone = s.top.is(Blocks.STONE);
        switch (biome) {
            case TROVALIA_THUNDER_FIELDS -> {
                if (s.grass() && s.patch > 0.72) {
                    s.soil(1, s.grain < 0.5 ? Blocks.COARSE_DIRT : Blocks.PACKED_MUD, Blocks.DIRT);
                }
            }
            case TROVALIA_SILVER_PLATEAU -> {
                if ((s.grass() || stone) && s.patch > 0.5) {
                    s.soil(2, s.grain < 0.45 ? Blocks.CALCITE : s.grain < 0.8 ? Blocks.DIORITE : Blocks.POLISHED_DIORITE, Blocks.DIORITE);
                }
            }
            case TROVALIA_WIND_HILLS -> {
                if (s.grass() && s.patch > 0.68) {
                    s.soil(1, s.grain < 0.6 ? Blocks.MOSS_BLOCK : Blocks.STONE, Blocks.DIRT);
                }
            }
            case TROVALIA_COPPER_WOODS -> {
                if (s.grass() && s.patch > 0.62) {
                    s.soil(1, s.grain < 0.7 ? Blocks.PODZOL : Blocks.ROOTED_DIRT, Blocks.DIRT);
                }
            }
            case TROVALIA_RAIN_VALE -> {
                if (s.grass() && s.patch > 0.66 && s.floor(s.x, s.z) >= 62) {
                    if (s.patch > 0.72) {
                        if (s.pool(Blocks.CLAY) && s.grain < 0.12) {
                            s.put(1, Blocks.LILY_PAD);
                        }
                    } else {
                        s.soil(1, Blocks.MUD, Blocks.DIRT);
                    }
                }
            }
            case TROVALIA_STORM_CLIFFS -> {
                if ((s.grass() || stone || s.top.is(Blocks.SNOW_BLOCK)) && s.patch > 0.35) {
                    s.soil(2, s.grain < 0.4 ? Blocks.TUFF : s.grain < 0.75 ? Blocks.STONE : Blocks.ANDESITE, Blocks.STONE);
                }
            }
            case TROVALIA_LIGHTNING_GROVE -> {
                if (s.grass() && s.patch > 0.6) {
                    s.soil(1, s.grain < 0.6 ? Blocks.COARSE_DIRT : Blocks.GRAVEL, Blocks.DIRT);
                }
            }
            default -> { }
        }
    }

    @Override
    public void feature(Spot s, RandomSource random, KingdomBiome biome) {
        switch (biome) {
            case TROVALIA_THUNDER_FIELDS -> {
                if (random.nextInt(6) == 0) {
                    strike(s, random);
                }
            }
            case TROVALIA_SILVER_PLATEAU -> {
                if (random.nextInt(4) == 0) {
                    s.boulder(random, 2 + random.nextInt(3), Blocks.POLISHED_DIORITE, Blocks.CALCITE, Blocks.DIORITE);
                }
            }
            case TROVALIA_WIND_HILLS -> {
                if (random.nextInt(9) == 0) {
                    arch(s, random);
                }
            }
            case TROVALIA_COPPER_WOODS -> {
                if (random.nextInt(5) == 0) {
                    s.boulder(random, 2 + random.nextInt(2), Blocks.RAW_COPPER_BLOCK, Blocks.WAXED_OXIDIZED_COPPER, Blocks.STONE, Blocks.COPPER_ORE);
                }
            }
            case TROVALIA_STORM_CLIFFS -> {
                if (random.nextInt(4) == 0) {
                    s.spike(random, 7 + random.nextInt(9), 0.35, Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE);
                }
            }
            case TROVALIA_LIGHTNING_GROVE -> {
                if (random.nextInt(3) == 0) {
                    charredTree(s, random);
                }
            }
            default -> { }
        }
    }

    /** Onde um raio caiu: terra queimada em estrela e um pilar de vidro no meio. */
    private static void strike(Spot s, RandomSource random) {
        for (int i = 0; i < 7; i++) {
            double angle = i * Math.PI * 2 / 7 + random.nextDouble();
            int length = 3 + random.nextInt(4);
            for (int r = 0; r < length; r++) {
                int x = s.x + (int) Math.round(Math.cos(angle) * r);
                int z = s.z + (int) Math.round(Math.sin(angle) * r);
                s.set(x, s.floor(x, z), z, r < 2 ? Blocks.BLACKSTONE : random.nextInt(3) == 0 ? Blocks.TUFF : Blocks.COARSE_DIRT);
            }
        }
        Block glass = random.nextBoolean() ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS;
        int high = 2 + random.nextInt(4);
        for (int j = 0; j < high; j++) {
            s.set(s.x, s.y + 1 + j, s.z, glass);
        }
        s.set(s.x, s.y, s.z, Blocks.SEA_LANTERN);
    }

    /** Arco de pedra esculpido pelo vento. */
    private static void arch(Spot s, RandomSource random) {
        int half = 4 + random.nextInt(2);
        boolean turned = random.nextBoolean();
        for (int i = -half; i <= half; i++) {
            int high = (int) Math.round(Math.sqrt(half * half - i * i) * 1.5) + 1;
            for (int thick = 0; thick < 2; thick++) {
                int x = s.x + (turned ? thick : i);
                int z = s.z + (turned ? i : thick);
                int from = Math.abs(i) >= half - 1 ? s.floor(x, z) - 1 : s.y + high - 1;
                for (int y = from; y <= s.y + high; y++) {
                    s.set(x, y, z, random.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE : random.nextBoolean() ? Blocks.STONE : Blocks.ANDESITE);
                }
            }
        }
    }

    /** Uma árvore que já levou raio demais, com um para-raios que alguém pôs no alto. */
    private static void charredTree(Spot s, RandomSource random) {
        int high = 6 + random.nextInt(6);
        for (int j = 0; j < high; j++) {
            s.set(s.x, s.y + 1 + j, s.z, j > high - 3 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_WOOD);
        }
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2 + random.nextDouble();
            int from = high / 2 + random.nextInt(Math.max(1, high / 2));
            for (int r = 1; r < 4; r++) {
                s.set(s.x + (int) Math.round(Math.cos(angle) * r), s.y + from + r / 2, s.z + (int) Math.round(Math.sin(angle) * r), Blocks.DARK_OAK_WOOD);
            }
        }
        s.set(s.x, s.y + 1 + high, s.z, random.nextInt(3) == 0 ? Blocks.LIGHTNING_ROD : Blocks.DARK_OAK_FENCE);
    }
}
