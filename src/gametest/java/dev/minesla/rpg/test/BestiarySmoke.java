package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.bestiary.Bestiary;
import dev.minesla.rpg.bestiary.Chapter;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.client.bestiary.BestiaryScreen;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/** O livro: {@code bestiario} mostra os estados de uma página e uma criatura por capítulo; {@code bestiario:todas}, todas as páginas. */
final class BestiarySmoke {
    /** Páginas de cada capítulo. O roteiro é montado antes de o jogo ler os dados. */
    private static final int[] SIZES = {24, 12, 10, 10, 10, 10, 4, 4, 24, 20};

    private BestiarySmoke() {}

    static void script(String name) {
        KeyMapping use = Minecraft.getInstance().options.keyUse;
        command(20, "item replace entity @s weapon.mainhand with minesla:bestiary");
        if (!name.endsWith(":todas")) {
            Supplier<EntityType<?>> wolf = () -> BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("minesla:ice_wolf"));
            open(use);
            page(wolf);
            shot(10, "1-em-branco");
            for (int kills : new int[] {1, 4, 5, 10}) {
                close();
                step(1, () -> SmokeClient.onServer(player -> {
                    for (int i = 0; i < kills; i++) {
                        Hunting.record(player, wolf.get());
                    }
                }));
                shot(10, "2-aviso-" + kills);
                open(use);
                page(wolf);
                shot(10, "2-abates-" + kills);
            }
            close();
        }
        command(5, "minesla bestiario @s");
        open(use);
        for (Chapter chapter : Chapter.values()) {
            int size = SIZES[chapter.ordinal()];
            for (int i = 0; i < size; i += name.endsWith(":todas") ? 1 : size - 1) {
                int index = i;
                page(() -> Bestiary.pages().get(chapter).get(index));
                shot(6, "3-" + chapter.ordinal() + "-" + index);
            }
        }
        close();
    }

    private static void open(KeyMapping use) {
        step(10, () -> SmokeClient.click(use));
        SmokeClient.until(() -> Minecraft.getInstance().screen instanceof BestiaryScreen);
    }

    private static void close() {
        step(2, () -> Minecraft.getInstance().setScreen(null));
    }

    private static void page(Supplier<EntityType<?>> type) {
        step(1, () -> ((BestiaryScreen) Minecraft.getInstance().screen).show(type.get()));
    }
}
