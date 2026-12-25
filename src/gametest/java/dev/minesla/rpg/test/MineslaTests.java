package dev.minesla.rpg.test;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod("minesla_tests")
public final class MineslaTests {
    public MineslaTests() {
        if (FMLEnvironment.dist == Dist.CLIENT && System.getProperty("minesla.smoke") != null) {
            SmokeClient.start(System.getProperty("minesla.smoke"));
        }
    }
}
