package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.registry.ModTags;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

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

    // Umbrália
    VIOLET_DEER(Temper.PEACEFUL, Body.DEER, 0.9F, 1.9F, 20, 0, 0.27, Voice.DEER, 1.3F, 0x745094, 0xDCAAFF),
    OWL(Temper.PEACEFUL, Body.OWL, 0.6F, 1.1F, 10, 0, 0.2, Voice.OWL, 0.45F, 0x604A64, 0xFFAE28),
    GLOW_TOAD(Temper.PEACEFUL, Body.TOAD, 0.8F, 0.7F, 12, 0, 0.22, Voice.FROG, 0.7F, 0x2A685A, 0x2CD8B8),
    GIANT_SNAIL(Temper.PEACEFUL, Body.SNAIL, 1.1F, 1.3F, 30, 0, 0.09, Voice.SLIME, 0.7F, 0x703E7C, 0xE4CEB0),

    SHADOW_SPIDER(Temper.HOSTILE, Body.SHADOW, 1.3F, 1.3F, 26, 5, 0.29, Voice.SPIDER, 0.6F, 0x1D1630, 0xB866FF),
    NIGHT_PANTHER(Temper.HOSTILE, Body.PANTHER, 0.9F, 1.1F, 32, 6, 0.33, Voice.CAT, 0.5F, 0x201A34, 0xB866FF),
    AWAKENED_TREE(Temper.TERRITORIAL, Body.TREE, 1.6F, 4.2F, 170, 12, 0.18, Voice.WOOD, 0.5F, 0x392A3C, 0x8A58C6),
    FUNGAL_ZOMBIE(Temper.HOSTILE, Body.FUNGAL, 0.6F, 1.95F, 30, 4, 0.22, Voice.ZOMBIE, 0.65F, 0x5E6C50, 0x9658C8),
    MARSH_WITCH(Temper.HOSTILE, Body.WITCH, 0.6F, 1.95F, 30, 4, 0.24, Voice.WITCH, 0.8F, 0x283E3A, 0x86D828);

    public enum Temper {
        /** Foge quando apanha. */
        PEACEFUL,
        /** Animal que revida quando apanha. */
        DEFENSIVE,
        /** Ataca quem chega perto e desiste de quem vai embora. */
        TERRITORIAL,
        HOSTILE;

        /** Animais se reproduzem; os outros são monstros. */
        public boolean isAnimal() {
            return this == PEACEFUL || this == DEFENSIVE;
        }
    }

    /** Esqueleto do modelo; bichos do mesmo tipo dividem as animações. */
    public enum Body {
        BEAST("wild_beast"), HARE("wild_hare"), PENGUIN("wild_penguin"), SPIDER("wild_spider"), HUMANOID("mob_humanoid"),
        // Umbrália
        DEER("wild_deer"), OWL("wild_owl"), TOAD("wild_toad"), SNAIL("wild_snail"), SHADOW("wild_shadow"), PANTHER("wild_panther"), TREE("wild_tree"),
        FUNGAL("wild_fungal"), WITCH("wild_witch");

        private final String animations;

        Body(String animations) {
            this.animations = animations;
        }

        public String animations() {
            return animations;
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
        // Umbrália
        DEER(SoundEvents.LLAMA_AMBIENT, SoundEvents.LLAMA_HURT, SoundEvents.LLAMA_DEATH),
        OWL(SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_HURT, SoundEvents.PARROT_DEATH),
        FROG(SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH),
        SLIME(SoundEvents.SLIME_SQUISH_SMALL, SoundEvents.SLIME_HURT_SMALL, SoundEvents.SLIME_DEATH_SMALL),
        CAT(SoundEvents.OCELOT_AMBIENT, SoundEvents.OCELOT_HURT, SoundEvents.OCELOT_DEATH),
        WOOD(SoundEvents.WOOD_STEP, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundEvents.RAVAGER_DEATH),
        WITCH(SoundEvents.WITCH_AMBIENT, SoundEvents.WITCH_HURT, SoundEvents.WITCH_DEATH);

        final SoundEvent ambient;
        final SoundEvent hurt;
        final SoundEvent death;

        Voice(SoundEvent ambient, SoundEvent hurt, SoundEvent death) {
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
        return body == Body.SPIDER || body == Body.SHADOW;
    }

    /** Os que não cabem ou não fazem sentido em cavernas. */
    boolean onlyUnderTheSky() {
        return this == ICE_WOLF || this == SNOW_TROLL;
    }

    /** Ficam fora das cavernas, mas a copa das árvores não atrapalha. */
    boolean livesInForests() {
        return this == NIGHT_PANTHER || this == AWAKENED_TREE;
    }

    boolean flies() {
        return this == OWL;
    }

    /** Animais que se fecham na casca em vez de fugir. */
    boolean hasShell() {
        return this == GIANT_SNAIL;
    }

    /** Raio, em blocos, em que um bicho territorial ataca quem entra. */
    double territory() {
        return this == AWAKENED_TREE ? 6.5 : 9;
    }
}
