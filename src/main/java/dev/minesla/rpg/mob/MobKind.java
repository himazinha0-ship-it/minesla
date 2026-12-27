package dev.minesla.rpg.mob;

import dev.minesla.rpg.dungeon.DungeonTheme;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Os mobs das dungeons, quatro para cada uma. Os golpes ficam em {@link MobAttacks}; os modelos, em {@code gerar_mobs.py}. */
public enum MobKind {
    GRAVE_SOLDIER(DungeonTheme.FORGOTTEN_CRYPT, Body.HUMANOID, 0.7F, 1.95F, 24, 3.5, 0.26, 1.5, 0x4CF0A0),
    GRAVEDIGGER(DungeonTheme.FORGOTTEN_CRYPT, Body.HUMANOID, 0.9F, 2.1F, 34, 5, 0.22, 2, 0x4CF0A0),
    WAILING_SOUL(DungeonTheme.FORGOTTEN_CRYPT, Body.FLOATER, 0.8F, 1.5F, 16, 3, 0.2, 6, 0x4CF0A0),
    BONE_CRAWLER(DungeonTheme.FORGOTTEN_CRYPT, Body.BEAST, 1.1F, 0.9F, 18, 3, 0.31, 1.2, 0xE8DCC0),

    CORRUPTED_APPRENTICE(DungeonTheme.ARCANE_TOWER, Body.HUMANOID, 0.7F, 2.0F, 20, 4, 0.24, 7, 0xA070FF),
    ENCHANTED_ARMOR(DungeonTheme.ARCANE_TOWER, Body.HUMANOID, 0.9F, 2.1F, 40, 5, 0.22, 1.8, 0xA070FF),
    LIVING_GRIMOIRE(DungeonTheme.ARCANE_TOWER, Body.FLOATER, 0.8F, 0.9F, 16, 3, 0.22, 6, 0xA070FF),
    HOMUNCULUS(DungeonTheme.ARCANE_TOWER, Body.HUMANOID, 0.6F, 1.2F, 14, 2.5, 0.33, 1, 0xC8A0FF),

    INFERNAL_SMITH(DungeonTheme.INFERNAL_FORGE, Body.HUMANOID, 1.0F, 2.3F, 46, 7, 0.24, 2, 0xFF7A18),
    EMBER_HOUND(DungeonTheme.INFERNAL_FORGE, Body.BEAST, 1.0F, 1.1F, 28, 6, 0.35, 1.4, 0xFF7A18),
    SLAG_GOLEM(DungeonTheme.INFERNAL_FORGE, Body.HUMANOID, 1.3F, 2.4F, 60, 8, 0.19, 2.2, 0xFF5A08),
    LIVING_SPARK(DungeonTheme.INFERNAL_FORGE, Body.FLOATER, 0.7F, 0.9F, 18, 5, 0.26, 5, 0xFFB030),

    ASH_ACOLYTE(DungeonTheme.CATHEDRAL_OF_ASHES, Body.HUMANOID, 0.7F, 2.0F, 30, 6, 0.24, 7, 0xFF9448),
    FLAGELLANT(DungeonTheme.CATHEDRAL_OF_ASHES, Body.HUMANOID, 0.7F, 1.95F, 34, 6, 0.33, 1.6, 0xFF6A30),
    CHARRED_GARGOYLE(DungeonTheme.CATHEDRAL_OF_ASHES, Body.FLOATER, 1.0F, 1.5F, 36, 7, 0.27, 4, 0xFF7A3C),
    WALKING_CENSER(DungeonTheme.CATHEDRAL_OF_ASHES, Body.BEAST, 1.1F, 1.7F, 42, 6, 0.24, 1.8, 0xFFB070),

    VOID_SENTINEL(DungeonTheme.VOID_SANCTUARY, Body.HUMANOID, 0.9F, 2.3F, 58, 10, 0.27, 2.6, 0xC04CFF),
    WANDERING_EYE(DungeonTheme.VOID_SANCTUARY, Body.FLOATER, 0.9F, 1.0F, 32, 8, 0.24, 7, 0xC04CFF),
    DEVOURER(DungeonTheme.VOID_SANCTUARY, Body.BEAST, 1.2F, 1.3F, 48, 10, 0.33, 1.5, 0xC04CFF),
    RIFT_WEAVER(DungeonTheme.VOID_SANCTUARY, Body.HUMANOID, 0.7F, 2.2F, 40, 8, 0.25, 7, 0xE09CFF),

    LOST_ASTRONOMER(DungeonTheme.BROKEN_OBSERVATORY, Body.HUMANOID, 0.7F, 2.1F, 38, 8, 0.24, 7, 0x9CC8FF),
    CELESTIAL_AUTOMATON(DungeonTheme.BROKEN_OBSERVATORY, Body.HUMANOID, 1.2F, 2.4F, 72, 11, 0.21, 2.2, 0xFFE08C),
    SERPENT_HATCHLING(DungeonTheme.BROKEN_OBSERVATORY, Body.FLOATER, 0.9F, 0.9F, 32, 8, 0.29, 5, 0x9CC8FF),
    CRYSTAL_CRAB(DungeonTheme.BROKEN_OBSERVATORY, Body.BEAST, 1.4F, 1.1F, 52, 9, 0.25, 1.6, 0xDCCBFF);

    /** Esqueleto do modelo. Mobs do mesmo tipo dividem as animações de {@code animations/mob_<tipo>.animation.json}. */
    public enum Body {
        HUMANOID, BEAST, FLOATER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final String id = name().toLowerCase(Locale.ROOT);
    private final DungeonTheme home;
    private final Body body;
    private final float width;
    private final float height;
    final double health;
    final double damage;
    final double speed;
    /** Distância que ele tenta manter do alvo. */
    final double range;
    private final int color;

    MobKind(DungeonTheme home, Body body, float width, float height, double health, double damage, double speed, double range, int color) {
        this.home = home;
        this.body = body;
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.range = range;
        this.color = color;
    }

    public static List<MobKind> of(DungeonTheme theme) {
        return Arrays.stream(values()).filter(kind -> kind.home == theme).toList();
    }

    public String id() {
        return id;
    }

    public DungeonTheme home() {
        return home;
    }

    public Body body() {
        return body;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public double health() {
        return health;
    }

    public double damage() {
        return damage;
    }

    public int color() {
        return color;
    }

    /** Os mobs do Nether não queimam, porque as salas deles têm lava. */
    public boolean fireproof() {
        return home == DungeonTheme.INFERNAL_FORGE || home == DungeonTheme.CATHEDRAL_OF_ASHES;
    }

    boolean flies() {
        return body == Body.FLOATER;
    }
}
