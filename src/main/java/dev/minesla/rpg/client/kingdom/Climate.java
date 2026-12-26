package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Hash;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** O tempo de cada país. É só visual: neva em Nevária sem que chova no resto do mundo. */
final class Climate {
    /** Duração de cada período de tempo aberto ou neve. */
    private static final int SPELL = 6000;
    private static float own;

    private Climate() {}

    static void tick(Minecraft minecraft) {
        var level = minecraft.level;
        if (level.dimension() != Level.OVERWORLD || minecraft.player == null) {
            own = 0;
            return;
        }
        boolean snowing = Country.at(minecraft.player.getX(), minecraft.player.getZ()) == Country.NEVARIA
                && Hash.unit(41, level.getDayTime() / SPELL, 3) < 0.75;
        float before = own;
        own = Math.clamp(own + (snowing ? 0.01F : -0.01F), 0, 0.7F);
        if (own > 0 || before > 0) {
            // O servidor só manda o valor quando ele muda, então o dele é o que sobra quando o nosso é menor.
            float real = level.getLevelData().isRaining() ? 1 : 0;
            level.setRainLevel(Math.max(real, own));
        }
    }
}
