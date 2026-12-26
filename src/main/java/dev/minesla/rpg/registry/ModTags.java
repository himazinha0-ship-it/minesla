package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Armas que podem ser usadas uma em cada mão. */
    public static final TagKey<Item> ONE_HANDED = item("one_handed");
    /** Blocos que as habilidades nunca quebram, além dos que têm conteúdo ou são duros demais. */
    public static final TagKey<Block> SKILL_IMMUNE = TagKey.create(Registries.BLOCK, Minesla.id("skill_immune"));

    /** Chão em que os animais dos reinos nascem. */
    public static final TagKey<Block> ANIMALS_SPAWN_ON = TagKey.create(Registries.BLOCK, Minesla.id("animals_spawn_on"));

    /** Chão do Nether em que os bichos de Cindária nascem. */
    public static final TagKey<Block> CINDARIA_SPAWN_ON = TagKey.create(Registries.BLOCK, Minesla.id("cindaria_spawn_on"));

    private ModTags() {}

    public static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, Minesla.id(path));
    }
}
