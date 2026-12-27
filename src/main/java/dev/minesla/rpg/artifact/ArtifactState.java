package dev.minesla.rpg.artifact;

/** Tempos dos bônus de 4 peças, em ticks do jogador. Só no servidor, nunca salvo. */
public final class ArtifactState {
    int hasteUntil;
    int echoUntil;
    int nextHeal;
    int nextMana;
}
