package dev.minesla.rpg.kingdom.home;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** As casas à venda, da mais barata para a mais cara, com o preço em Coroas. */
public enum HomeKind {
    SHACK(300), COTTAGE(700), PORCH(1000), LONGHOUSE(1400), TOWNHOUSE(2500), TALL(4000), TOWER(6000), NOBLE(10_000), MANSION(30_000);

    public final int price;

    HomeKind(int price) {
        this.price = price;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("home.minesla." + id());
    }
}
