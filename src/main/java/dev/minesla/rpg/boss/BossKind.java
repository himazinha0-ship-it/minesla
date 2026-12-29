package dev.minesla.rpg.boss;

import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Os seis bosses das dungeons do mundo, os doze das missões da guilda e o da pesca. As armas são os próprios itens que eles soltam, então o jogador vê o
 * que pode ganhar.
 */
public enum BossKind {
    TOMB_KING(1.8F, 4.6F, 960, 8, 0.24, 0x4CF0A0, BossBarColor.GREEN, "kings_ruin", null),
    CORRUPTED_ARCHMAGE(1.3F, 3.6F, 840, 7, 0.25, 0xA070FF, BossBarColor.PURPLE, "archmage_eye", "arcane_blade"),
    MAGMA_COLOSSUS(3.2F, 4.6F, 1680, 13, 0.2, 0xFF7A18, BossBarColor.YELLOW, "forge_heart", null),
    ASH_PRIESTESS(1.2F, 3.5F, 1380, 11, 0.3, 0xFF9448, BossBarColor.RED, "ash_reaper", "ritual_dagger"),
    VOID_GUARDIAN(1.9F, 4.6F, 2280, 16, 0.28, 0xC04CFF, BossBarColor.PURPLE, "horizon_spear", "void_fragment"),
    ASTRAL_SERPENT(2.4F, 2.0F, 2040, 14, 0.3, 0x9CC8FF, BossBarColor.BLUE, null, null),

    // Missões, do rank E ao S.
    RUSTED_FOREMAN(1.7F, 3.5F, 800, 8, 0.24, 0xFFB45A, BossBarColor.YELLOW, "foremans_pick", null, true),
    GOBLIN_KING(2.0F, 3.1F, 850, 8, 0.27, 0x9CD04A, BossBarColor.GREEN, "royal_club", null, true),
    FUNGAL_MATRON(1.6F, 4.4F, 1300, 10, 0.24, 0xB8E05A, BossBarColor.GREEN, "spore_sickle", null, true),
    HEADLESS_EXECUTIONER(1.8F, 3.9F, 1400, 11, 0.25, 0x7FE8E0, BossBarColor.WHITE, "last_sentence", null, true),
    FROST_KNIGHT(1.6F, 4.4F, 1900, 13, 0.27, 0x7FD8FF, BossBarColor.BLUE, "everfrost", null, true),
    SILK_WEAVER(2.0F, 3.7F, 1800, 12, 0.32, 0xFF5A78, BossBarColor.RED, "widow_fang", "widow_fang", true),
    IRON_GENERAL(1.8F, 4.8F, 2550, 16, 0.28, 0xFFA060, BossBarColor.RED, "warbanner", null, true),
    ABYSSAL_PRIEST(1.7F, 4.6F, 2450, 15, 0.26, 0x4CE0E8, BossBarColor.BLUE, "tide_trident", null, true),
    THUNDER_HERALD(1.8F, 4.3F, 3000, 18, 0.32, 0xFFE860, BossBarColor.YELLOW, "skybreaker", null, true),
    CRIMSON_COUNT(1.4F, 3.9F, 2900, 17, 0.33, 0xFF3048, BossBarColor.RED, "crimson_rapier", null, true),
    ETERNAL_CLOCKMAKER(1.7F, 4.9F, 3400, 20, 0.29, 0xFFD070, BossBarColor.YELLOW, "minute_hand", null, true),
    ECLIPSE_SERAPH(1.8F, 4.8F, 3500, 20, 0.33, 0xFFC860, BossBarColor.PURPLE, "eclipse_blade", null, true),

    /** Só sai da água, na ponta de uma linha de pesca. */
    DROWNED_ADMIRAL(1.8F, 4.6F, 2100, 14, 0.27, 0x3CD8C0, BossBarColor.GREEN, "wreck_anchor", null);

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
    private final boolean quest;

    BossKind(float width, float height, double health, double damage, double speed, int color, BossBarColor bar,
            @Nullable String mainHand, @Nullable String offHand) {
        this(width, height, health, damage, speed, color, bar, mainHand, offHand, false);
    }

    BossKind(float width, float height, double health, double damage, double speed, int color, BossBarColor bar,
            @Nullable String mainHand, @Nullable String offHand, boolean quest) {
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.color = color;
        this.bar = bar;
        this.mainHand = mainHand;
        this.offHand = offHand;
        this.quest = quest;
    }

    /** Só aparece nas dungeons das missões da guilda. */
    public boolean isQuest() {
        return quest;
    }

    /** Mora em uma das dungeons que nascem com o mundo. */
    public boolean isWorld() {
        return !quest && !isMarine();
    }

    /** Vem da pesca: anda sobre a água e a lava e vai embora se a luta acabar. */
    public boolean isMarine() {
        return this == DROWNED_ADMIRAL;
    }

    /** Quanto dano ele aguenta de um jogador no nível 1. */
    public double endurance() {
        return health;
    }

    /** Anda sem mexer as pernas. */
    boolean floats() {
        return this == CORRUPTED_ARCHMAGE || this == FUNGAL_MATRON || this == ABYSSAL_PRIEST || this == ECLIPSE_SERAPH;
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
