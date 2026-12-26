package dev.minesla.rpg.boss;

import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Os seis bosses do mundo e os doze das missões da guilda. As armas são os próprios itens que eles soltam, então o jogador vê o
 * que pode ganhar.
 */
public enum BossKind {
    TOMB_KING(1.8F, 4.6F, 320, 8, 0.24, 0x4CF0A0, BossBarColor.GREEN, "kings_ruin", null),
    CORRUPTED_ARCHMAGE(1.3F, 3.6F, 280, 7, 0.25, 0xA070FF, BossBarColor.PURPLE, "archmage_eye", "arcane_blade"),
    MAGMA_COLOSSUS(3.2F, 4.6F, 560, 13, 0.2, 0xFF7A18, BossBarColor.YELLOW, "forge_heart", null),
    ASH_PRIESTESS(1.2F, 3.5F, 460, 11, 0.3, 0xFF9448, BossBarColor.RED, "ash_reaper", "ritual_dagger"),
    VOID_GUARDIAN(1.9F, 4.6F, 760, 16, 0.28, 0xC04CFF, BossBarColor.PURPLE, "horizon_spear", "void_fragment"),
    ASTRAL_SERPENT(2.4F, 2.0F, 680, 14, 0.3, 0x9CC8FF, BossBarColor.BLUE, null, null),

    // Missões, do rank E ao S. O jogo não deixa a vida passar de 1024, então o que passa de 1000 vira divisão do dano recebido.
    RUSTED_FOREMAN(1.7F, 3.5F, 800, 8, 0.24, 0xFFB45A, BossBarColor.YELLOW, "foremans_pick", null, true),
    GOBLIN_KING(2.0F, 3.1F, 850, 8, 0.27, 0x9CD04A, BossBarColor.GREEN, "royal_club", null, true),
    FUNGAL_MATRON(1.6F, 4.4F, 1300, 12, 0.24, 0xB8E05A, BossBarColor.GREEN, "spore_sickle", null, true),
    HEADLESS_EXECUTIONER(1.8F, 3.9F, 1400, 13, 0.25, 0x7FE8E0, BossBarColor.WHITE, "last_sentence", null, true),
    FROST_KNIGHT(1.6F, 4.4F, 1900, 16, 0.27, 0x7FD8FF, BossBarColor.BLUE, "everfrost", null, true),
    SILK_WEAVER(2.0F, 3.7F, 1800, 15, 0.32, 0xFF5A78, BossBarColor.RED, "widow_fang", "widow_fang", true),
    IRON_GENERAL(1.8F, 4.8F, 2550, 22, 0.28, 0xFFA060, BossBarColor.RED, "warbanner", null, true),
    ABYSSAL_PRIEST(1.7F, 4.6F, 2450, 21, 0.26, 0x4CE0E8, BossBarColor.BLUE, "tide_trident", null, true),
    THUNDER_HERALD(1.8F, 4.3F, 3000, 30, 0.32, 0xFFE860, BossBarColor.YELLOW, "skybreaker", null, true),
    CRIMSON_COUNT(1.4F, 3.9F, 2900, 29, 0.33, 0xFF3048, BossBarColor.RED, "crimson_rapier", null, true),
    ETERNAL_CLOCKMAKER(1.7F, 4.9F, 3400, 38, 0.29, 0xFFD070, BossBarColor.YELLOW, "minute_hand", null, true),
    ECLIPSE_SERAPH(1.8F, 4.8F, 3500, 40, 0.33, 0xFFC860, BossBarColor.PURPLE, "eclipse_blade", null, true);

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
    /** Por quanto o dano recebido é dividido, além do nível dos jogadores. */
    final float toughness;
    private final boolean quest;

    BossKind(float width, float height, double health, double damage, double speed, int color, BossBarColor bar,
            @Nullable String mainHand, @Nullable String offHand) {
        this(width, height, health, damage, speed, color, bar, mainHand, offHand, false);
    }

    BossKind(float width, float height, double health, double damage, double speed, int color, BossBarColor bar,
            @Nullable String mainHand, @Nullable String offHand, boolean quest) {
        this.width = width;
        this.height = height;
        this.health = Math.min(health, 1000);
        this.damage = damage;
        this.speed = speed;
        this.color = color;
        this.bar = bar;
        this.mainHand = mainHand;
        this.offHand = offHand;
        this.toughness = (float) Math.max(1, health / 1000);
        this.quest = quest;
    }

    /** Só aparece nas dungeons das missões da guilda. */
    public boolean isQuest() {
        return quest;
    }

    /** Quanto dano ele aguenta de um jogador no nível 1. */
    public double endurance() {
        return health * toughness;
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
