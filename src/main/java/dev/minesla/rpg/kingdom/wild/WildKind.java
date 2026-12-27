package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.registry.ModTags;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Os bichos e monstros que vivem nos biomas dos reinos. Um bicho novo é uma linha aqui, os golpes em {@link WildAttacks}, o modelo em
 * {@code gerar_bichos.py} e o saque em {@code gerar_dados.py}. Os biomas em que cada um nasce saem de {@code gerar_reinos.py}.
 */
public enum WildKind {
    // Nevária
    MOOSE(Temper.DEFENSIVE, Body.BEAST, 1.4F, 2.2F, 40, 7, 0.22, Voice.COW, 0.75F, 0x543828, 0xDCC394),
    PENGUIN(Temper.PEACEFUL, Body.PENGUIN, 0.5F, 1.1F, 10, 0, 0.18, Voice.CHICKEN, 0.6F, 0x181E2A, 0xF4F8FA),
    GIANT_HARE(Temper.PEACEFUL, Body.HARE, 0.8F, 1.1F, 16, 0, 0.3, Voice.RABBIT, 0.6F, 0xECF0F6, 0xDCAAA8),
    MUSK_OX(Temper.PEACEFUL, Body.BEAST, 1.4F, 1.6F, 36, 0, 0.18, Voice.COW, 0.55F, 0x3A261A, 0xBCA484),

    ICE_WOLF(Temper.HOSTILE, Body.BEAST, 0.9F, 1.1F, 24, 5, 0.32, Voice.WOLF, 0.9F, 0x86A6C0, 0xC4F0FF),
    CAVE_BEAR(Temper.TERRITORIAL, Body.BEAST, 1.6F, 1.7F, 64, 8, 0.27, Voice.BEAR, 0.75F, 0x42332F, 0xA8927E),
    SNOW_TROLL(Temper.HOSTILE, Body.HUMANOID, 1.8F, 3.2F, 150, 12, 0.23, Voice.TROLL, 0.7F, 0xC4D6E4, 0x4C6A8A),
    FROZEN_ZOMBIE(Temper.HOSTILE, Body.HUMANOID, 0.6F, 1.95F, 28, 4, 0.23, Voice.ZOMBIE, 0.8F, 0x5A8E9E, 0xC0ECFF),
    ICE_SPIDER(Temper.HOSTILE, Body.SPIDER, 1.4F, 0.9F, 24, 4, 0.3, Voice.SPIDER, 1.2F, 0x1E4058, 0x86CDF0),

    // Trovália
    SHOCK_RAM(Temper.DEFENSIVE, Body.RAM, 1.1F, 1.4F, 20, 5, 0.23, Voice.SHEEP, 0.8F, 0xD8D2C0, 0xF8CC20),
    SILVER_HERON(Temper.PEACEFUL, Body.HERON, 0.6F, 1.7F, 12, 0, 0.24, Voice.HERON, 0.5F, 0xC4CEDA, 0x3E4C66),
    /** Domável e montável: a criatura é {@link WindHorse}. */
    WIND_HORSE(Temper.PEACEFUL, Body.HORSE, 1.4F, 1.6F, 28, 0, 0.34, Voice.HORSE, 1.15F, 0x8FB4BC, 0xF2FBFA),
    COPPER_LIZARD(Temper.PEACEFUL, Body.LIZARD, 0.9F, 0.55F, 12, 0, 0.32, Voice.LIZARD, 0.8F, 0xC86E44, 0x4FAE92),

    STORM_FALCON(Temper.HOSTILE, Body.FALCON, 1.1F, 0.9F, 26, 6, 0.36, Voice.FALCON, 1.4F, 0x2E3850, 0xFFE25A),
    ELECTRIC_BOAR(Temper.HOSTILE, Body.BOAR, 1.3F, 1.3F, 42, 7, 0.28, Voice.BOAR, 0.9F, 0x3A3240, 0xF8CC20),
    BROKEN_COPPER_GOLEM(Temper.HOSTILE, Body.GOLEM, 1.7F, 3, 160, 13, 0.21, Voice.GOLEM, 0.6F, 0xB4603C, 0x3E9A82),
    LIGHTNING_SKELETON(Temper.HOSTILE, Body.ARCHER, 0.6F, 1.99F, 24, 5, 0.25, Voice.SKELETON, 1.2F, 0xD8D0B8, 0x1F5E66),
    STORM_CREEPER(Temper.HOSTILE, Body.CREEPER, 0.7F, 1.8F, 26, 9, 0.23, Voice.CREEPER, 0.8F, 0x465670, 0xFFE25A),

    // Solária
    PACK_CAMEL(Temper.PEACEFUL, Body.CAMEL, 1.6F, 2.5F, 36, 0, 0.2, Voice.CAMEL, 0.9F, 0xB98C56, 0xA02424),
    ANTELOPE(Temper.PEACEFUL, Body.ANTELOPE, 0.9F, 1.7F, 18, 0, 0.34, Voice.GOAT, 1.3F, 0xBC7034, 0x321C10),
    MEERKAT(Temper.PEACEFUL, Body.MEERKAT, 0.5F, 0.9F, 8, 0, 0.27, Voice.FOX, 1.7F, 0xCCB28A, 0x423024),
    TOUCAN(Temper.PEACEFUL, Body.TOUCAN, 0.5F, 0.8F, 8, 0, 0.2, Voice.PARROT, 0.7F, 0x1C1C28, 0xFA8420),

    EMBER_SCORPION(Temper.HOSTILE, Body.SCORPION, 1.5F, 1.1F, 30, 5, 0.26, Voice.SILVERFISH, 0.5F, 0x441C16, 0xFF7414),
    HYENA(Temper.HOSTILE, Body.HYENA, 0.9F, 1.3F, 22, 3.5, 0.32, Voice.WOLF, 1.4F, 0xA0855C, 0x281E1A),
    FIRE_LION(Temper.HOSTILE, Body.LION, 1.8F, 2, 150, 12, 0.28, Voice.TROLL, 1.1F, 0xB84E1A, 0xFFB63C),
    MUMMIFIED_ZOMBIE(Temper.HOSTILE, Body.MUMMY, 0.6F, 1.95F, 30, 4.5, 0.21, Voice.HUSK, 0.8F, 0xB4A27A, 0x2060B8),
    DUNE_SPIDER(Temper.HOSTILE, Body.DUNE_SPIDER, 1.6F, 0.9F, 26, 4.5, 0.3, Voice.SPIDER, 0.8F, 0xCEA264, 0x5C3318),

    // Umbrália
    VIOLET_DEER(Temper.PEACEFUL, Body.DEER, 0.9F, 1.9F, 20, 0, 0.27, Voice.DEER, 1.3F, 0x745094, 0xDCAAFF),
    OWL(Temper.PEACEFUL, Body.OWL, 0.6F, 1.1F, 10, 0, 0.2, Voice.OWL, 0.45F, 0x604A64, 0xFFAE28),
    GLOW_TOAD(Temper.PEACEFUL, Body.TOAD, 0.8F, 0.7F, 12, 0, 0.22, Voice.FROG, 0.7F, 0x2A685A, 0x2CD8B8),
    GIANT_SNAIL(Temper.PEACEFUL, Body.SNAIL, 1.1F, 1.3F, 30, 0, 0.09, Voice.SLIME, 0.7F, 0x703E7C, 0xE4CEB0),

    SHADOW_SPIDER(Temper.HOSTILE, Body.SHADOW, 1.3F, 1.3F, 26, 5, 0.29, Voice.SPIDER, 0.6F, 0x1D1630, 0xB866FF),
    NIGHT_PANTHER(Temper.HOSTILE, Body.PANTHER, 0.9F, 1.1F, 32, 6, 0.33, Voice.CAT, 0.5F, 0x201A34, 0xB866FF),
    AWAKENED_TREE(Temper.TERRITORIAL, Body.TREE, 1.6F, 4.2F, 170, 12, 0.18, Voice.WOOD, 0.5F, 0x392A3C, 0x8A58C6),
    FUNGAL_ZOMBIE(Temper.HOSTILE, Body.FUNGAL, 0.6F, 1.95F, 30, 4, 0.22, Voice.ZOMBIE, 0.65F, 0x5E6C50, 0x9658C8),
    MARSH_WITCH(Temper.HOSTILE, Body.WITCH, 0.6F, 1.95F, 30, 4, 0.24, Voice.WITCH, 0.8F, 0x283E3A, 0x86D828),

    // Estelária
    DRIFTING_JELLYFISH(Temper.PEACEFUL, Body.JELLYFISH, 0.9F, 1.3F, 14, 0, 0.12, Voice.JELLYFISH, 1.2F, 0x463C98, 0xD8CCF2),
    ECLIPSE_HUNTER(Temper.HOSTILE, Body.HUNTER, 0.7F, 2.5F, 44, 8, 0.31, Voice.ILLUSIONER, 0.6F, 0x101434, 0xFFBC58),
    /** Só luta com quem a fere. */
    STAR_WHALE(Temper.NEUTRAL, Body.WHALE, 5, 3.4F, 260, 14, 0.4, Voice.WHALE, 0.4F, 0x242C70, 0xE0C4FF),
    // Cindária, nos biomas do Nether
    BASALT_ARMADILLO(Temper.PEACEFUL, Body.ARMADILLO, 0.9F, 0.9F, 26, 0, 0.19, Voice.LIZARD, 0.6F, 0x504C56, 0xFF8C1C),
    ASH_BAT(Temper.HOSTILE, Body.BAT, 0.9F, 0.8F, 18, 4.5, 0.34, Voice.BAT, 0.6F, 0x242124, 0xA8A0A2),
    LAVA_SERPENT(Temper.HOSTILE, Body.LAVA_SERPENT, 1.6F, 1.5F, 180, 13, 0.26, Voice.SERPENT, 0.5F, 0x1E161C, 0xFF7414);

    public enum Temper {
        /** Foge quando apanha. */
        PEACEFUL,
        /** Animal que revida quando apanha. */
        DEFENSIVE,
        /** Ataca quem chega perto e desiste de quem vai embora. */
        TERRITORIAL,
        HOSTILE,
        /** Monstro que só ataca quem o fere. */
        NEUTRAL;

        /** Animais se reproduzem; os outros são monstros. */
        public boolean isAnimal() {
            return this == PEACEFUL || this == DEFENSIVE;
        }
    }

    /** Esqueleto do modelo; bichos do mesmo tipo dividem as animações. */
    public enum Body {
        BEAST("wild_beast"), HARE("wild_hare"), PENGUIN("wild_penguin"), SPIDER("wild_spider"), HUMANOID("mob_humanoid"),
        // Trovália
        RAM("wild_ram"), HERON("wild_heron"), HORSE("wild_horse"), LIZARD("wild_lizard"), FALCON("wild_falcon"), BOAR("wild_boar"),
        GOLEM("wild_golem"), ARCHER("wild_archer"), CREEPER("wild_creeper"),

        // Solária
        CAMEL("wild_camel"), ANTELOPE("wild_antelope"), MEERKAT("wild_meerkat"), TOUCAN("wild_toucan"), SCORPION("wild_scorpion"),
        HYENA("wild_hyena"), LION("wild_lion"), MUMMY("wild_mummy"), DUNE_SPIDER("wild_dune_spider"),

        // Umbrália
        DEER("wild_deer"), OWL("wild_owl"), TOAD("wild_toad"), SNAIL("wild_snail"), SHADOW("wild_shadow"), PANTHER("wild_panther"), TREE("wild_tree"),
        FUNGAL("wild_fungal"), WITCH("wild_witch"),

        // Estelária
        JELLYFISH("wild_jellyfish"), HUNTER("wild_hunter"), WHALE("wild_whale"),
        // Cindária
        ARMADILLO("wild_armadillo"), BAT("wild_bat"), LAVA_SERPENT("wild_lava_serpent");

        private final String animations;

        Body(String animations) {
            this.animations = animations;
        }

        public String animations() {
            return animations;
        }

        /** Tem a animação {@code run}. */
        boolean runs() {
            return this == BEAST || this == HORSE || this == BOAR || this == CAMEL || this == ANTELOPE || this == HYENA || this == LION
                    || this == DEER || this == PANTHER;
        }
    }

    enum Voice {
        COW(SoundEvents.COW_AMBIENT, SoundEvents.COW_HURT, SoundEvents.COW_DEATH),
        CHICKEN(SoundEvents.CHICKEN_AMBIENT, SoundEvents.CHICKEN_HURT, SoundEvents.CHICKEN_DEATH),
        RABBIT(SoundEvents.RABBIT_AMBIENT, SoundEvents.RABBIT_HURT, SoundEvents.RABBIT_DEATH),
        WOLF(SoundEvents.WOLF_GROWL, SoundEvents.WOLF_HURT, SoundEvents.WOLF_DEATH),
        BEAR(SoundEvents.POLAR_BEAR_AMBIENT, SoundEvents.POLAR_BEAR_HURT, SoundEvents.POLAR_BEAR_DEATH),
        TROLL(SoundEvents.RAVAGER_AMBIENT, SoundEvents.RAVAGER_HURT, SoundEvents.RAVAGER_DEATH),
        ZOMBIE(SoundEvents.ZOMBIE_AMBIENT, SoundEvents.ZOMBIE_HURT, SoundEvents.ZOMBIE_DEATH),
        SPIDER(SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH),
        // Trovália
        SHEEP(SoundEvents.SHEEP_AMBIENT, SoundEvents.SHEEP_HURT, SoundEvents.SHEEP_DEATH),
        HERON(SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_HURT, SoundEvents.PARROT_DEATH),
        HORSE(SoundEvents.HORSE_AMBIENT, SoundEvents.HORSE_HURT, SoundEvents.HORSE_DEATH),
        LIZARD(SoundEvents.ARMADILLO_AMBIENT, SoundEvents.ARMADILLO_HURT, SoundEvents.ARMADILLO_DEATH),
        FALCON(SoundEvents.PHANTOM_AMBIENT, SoundEvents.PHANTOM_HURT, SoundEvents.PHANTOM_DEATH),
        BOAR(SoundEvents.HOGLIN_AMBIENT, SoundEvents.HOGLIN_HURT, SoundEvents.HOGLIN_DEATH),
        GOLEM(SoundEvents.IRON_GOLEM_REPAIR, SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH),
        SKELETON(SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH),
        /** Silencioso até acender, como o do jogo. */
        CREEPER(null, SoundEvents.CREEPER_HURT, SoundEvents.CREEPER_DEATH),
        // Umbrália
        DEER(SoundEvents.LLAMA_AMBIENT, SoundEvents.LLAMA_HURT, SoundEvents.LLAMA_DEATH),
        OWL(SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_HURT, SoundEvents.PARROT_DEATH),
        FROG(SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH),
        SLIME(SoundEvents.SLIME_SQUISH_SMALL, SoundEvents.SLIME_HURT_SMALL, SoundEvents.SLIME_DEATH_SMALL),
        CAT(SoundEvents.OCELOT_AMBIENT, SoundEvents.OCELOT_HURT, SoundEvents.OCELOT_DEATH),
        WOOD(SoundEvents.WOOD_STEP, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundEvents.RAVAGER_DEATH),
        WITCH(SoundEvents.WITCH_AMBIENT, SoundEvents.WITCH_HURT, SoundEvents.WITCH_DEATH),

        // Solária
        CAMEL(SoundEvents.CAMEL_AMBIENT, SoundEvents.CAMEL_HURT, SoundEvents.CAMEL_DEATH),
        GOAT(SoundEvents.GOAT_AMBIENT, SoundEvents.GOAT_HURT, SoundEvents.GOAT_DEATH),
        FOX(SoundEvents.FOX_AMBIENT, SoundEvents.FOX_HURT, SoundEvents.FOX_DEATH),
        PARROT(SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_HURT, SoundEvents.PARROT_DEATH),
        SILVERFISH(SoundEvents.SILVERFISH_AMBIENT, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH),
        HUSK(SoundEvents.HUSK_AMBIENT, SoundEvents.HUSK_HURT, SoundEvents.HUSK_DEATH),

        // Estelária
        JELLYFISH(SoundEvents.AMETHYST_BLOCK_CHIME, SoundEvents.SLIME_HURT_SMALL, SoundEvents.SLIME_DEATH_SMALL),
        ILLUSIONER(SoundEvents.ILLUSIONER_AMBIENT, SoundEvents.ILLUSIONER_HURT, SoundEvents.ILLUSIONER_DEATH),
        WHALE(SoundEvents.DOLPHIN_AMBIENT, SoundEvents.DOLPHIN_HURT, SoundEvents.DOLPHIN_DEATH),
        // Cindária
        BAT(SoundEvents.BAT_AMBIENT, SoundEvents.BAT_HURT, SoundEvents.BAT_DEATH),
        SERPENT(SoundEvents.BLAZE_AMBIENT, SoundEvents.BLAZE_HURT, SoundEvents.BLAZE_DEATH);

        final @Nullable SoundEvent ambient;
        final SoundEvent hurt;
        final SoundEvent death;

        Voice(@Nullable SoundEvent ambient, SoundEvent hurt, SoundEvent death) {
            this.ambient = ambient;
            this.hurt = hurt;
            this.death = death;
        }
    }

    private final String id = name().toLowerCase(Locale.ROOT);
    private final Temper temper;
    private final Body body;
    private final float width;
    private final float height;
    final double health;
    final double damage;
    final double speed;
    final Voice voice;
    final float pitch;
    private final int color;
    private final int spots;
    /** O que atrai e reproduz o animal: {@code minesla:animal_food/<id>}. */
    final TagKey<Item> food = ModTags.item("animal_food/" + id);

    WildKind(Temper temper, Body body, float width, float height, double health, double damage, double speed, Voice voice, float pitch,
            int color, int spots) {
        this.temper = temper;
        this.body = body;
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.voice = voice;
        this.pitch = pitch;
        this.color = color;
        this.spots = spots;
    }

    public static List<WildKind> animals() {
        return Arrays.stream(values()).filter(kind -> kind.temper.isAnimal()).toList();
    }

    public static List<WildKind> monsters() {
        return Arrays.stream(values()).filter(kind -> !kind.temper.isAnimal()).toList();
    }

    public String id() {
        return id;
    }

    public Temper temper() {
        return temper;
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

    /** Cores do ovo. */
    public int color() {
        return color;
    }

    public int spots() {
        return spots;
    }

    boolean climbs() {
        return body == Body.SPIDER || body == Body.DUNE_SPIDER || body == Body.SHADOW;
    }

    boolean flies() {
        return this == TOUCAN || this == STORM_FALCON || this == OWL || this == ASH_BAT || drifts();
    }

    /** Vive no ar e passa por cima do vazio, sem nunca pousar: veja {@link Sky}. */
    boolean drifts() {
        return this == DRIFTING_JELLYFISH || this == STAR_WHALE;
    }

    /** Quando se esconde, some de verdade, em vez de só mudar de pose. */
    public boolean vanishes() {
        return this == SHADOW_SPIDER || this == ECLIPSE_HUNTER;
    }

    /** Vive em bando, e todos respondem quando um apanha. */
    boolean hunts() {
        return this == ICE_WOLF || this == HYENA || this == ASH_BAT;
    }

    /** O mais forte do país: raro, com saque e XP maiores. */
    boolean rare() {
        return this == SNOW_TROLL || this == BROKEN_COPPER_GOLEM || this == FIRE_LION || this == AWAKENED_TREE
                || this == STAR_WHALE || this == LAVA_SERPENT;
    }

    public boolean fireproof() {
        return this == EMBER_SCORPION || this == FIRE_LION || livesInTheNether();
    }

    /** Bichos de Cindária: nascem nos biomas do Nether, onde não há céu nem dia. */
    public boolean livesInTheNether() {
        return this == BASALT_ARMADILLO || this == ASH_BAT || this == LAVA_SERPENT;
    }

    /** Nada na lava e volta para ela: veja {@link LavaSwim}. */
    boolean swimsInLava() {
        return this == LAVA_SERPENT;
    }

    /** Os que não cabem ou não fazem sentido em cavernas. */
    boolean onlyUnderTheSky() {
        return !livesInTheNether() && (hunts() || rare() || flies() || this == ELECTRIC_BOAR);
    }

    /** Luta de longe e recua de quem chega perto. */
    boolean keepsAway() {
        return body == Body.ARCHER;
    }

    /** Carregado de eletricidade: raios não o ferem e os golpes soltam faíscas. */
    boolean isCharged() {
        return switch (this) {
            case SHOCK_RAM, STORM_FALCON, ELECTRIC_BOAR, BROKEN_COPPER_GOLEM, LIGHTNING_SKELETON, STORM_CREEPER -> true;
            default -> false;
        };
    }

    /** Ficam fora das cavernas, mas a copa das árvores não atrapalha. */
    boolean livesInForests() {
        return this == NIGHT_PANTHER || this == AWAKENED_TREE;
    }

    /** Animais que se fecham na casca em vez de fugir. */
    boolean hasShell() {
        return this == GIANT_SNAIL || this == BASALT_ARMADILLO;
    }

    /** Raio, em blocos, em que um bicho territorial ataca quem entra. */
    double territory() {
        return this == AWAKENED_TREE ? 6.5 : 9;
    }
}
