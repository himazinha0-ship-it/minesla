package dev.minesla.rpg.registry;

import net.minecraft.world.level.GameRules;

public final class ModGameRules {
    /** Se as habilidades de armas podem quebrar blocos. Também aparece na criação do mundo. */
    public static final GameRules.Key<GameRules.BooleanValue> SKILLS_BREAK_BLOCKS = GameRules.register(
            "mineslaSkillsBreakBlocks", GameRules.Category.PLAYER, GameRules.BooleanValue.create(true));

    private ModGameRules() {}

    /** Carrega a classe, o que registra as regras. Precisa acontecer antes de abrir um mundo. */
    public static void register() {}
}
