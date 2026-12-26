package dev.minesla.rpg.stats;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Acompanhamento da velocidade de um jogador entre um tick e outro. Só no servidor, nunca salvo. */
public final class SpeedState {
    @Nullable Vec3 lastPosition;
    boolean nearBoss;
    /** Limite pelo terreno, que muda aos poucos. */
    double terrainLimit = SpeedService.MAX;
}
