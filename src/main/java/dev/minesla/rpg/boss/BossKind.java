package dev.minesla.rpg.boss;

import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Os seis bosses. As armas são os próprios itens que eles soltam, então o jogador vê o que pode ganhar. */
public enum BossKind {
    TOMB_KING(1.8F, 4.6F, 960, 8, 0.24, 0x4CF0A0, BossBarColor.GREEN, "kings_ruin", null),
    CORRUPTED_ARCHMAGE(1.3F, 3.6F, 840, 7, 0.25, 0xA070FF, BossBarColor.PURPLE, "archmage_eye", "arcane_blade"),
    MAGMA_COLOSSUS(3.2F, 4.6F, 1680, 13, 0.2, 0xFF7A18, BossBarColor.YELLOW, "forge_heart", null),
    ASH_PRIESTESS(1.2F, 3.5F, 1380, 11, 0.3, 0xFF9448, BossBarColor.RED, "ash_reaper", "ritual_dagger"),
    VOID_GUARDIAN(1.9F, 4.6F, 2280, 16, 0.28, 0xC04CFF, BossBarColor.PURPLE, "horizon_spear", "void_fragment"),
    ASTRAL_SERPENT(2.4F, 2.0F, 2040, 14, 0.3, 0x9CC8FF, BossBarColor.BLUE, null, null);

    private final String id = name().toLowerCase(Locale.ROOT);
    final float width;
    final float height;
    final double health;
    final double damage;
    final double speed;
    final int color;
    final BossBarColor bar;
    private final @Nullable String mainHand;
    private final @Nullable String offHand;

    BossKind(float width, float height, double health, double damage, double speed, int color, BossBarColor bar,
            @Nullable String mainHand, @Nullable String offHand) {
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.color = color;
        this.bar = bar;
        this.mainHand = mainHand;
        this.offHand = offHand;
    }

    public String id() {
        return id;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public int color() {
        return color;
    }

    public ItemStack weapon(boolean main) {
        String name = main ? mainHand : offHand;
        return name == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.get(Minesla.id(name)).getDefaultInstance();
    }
}
