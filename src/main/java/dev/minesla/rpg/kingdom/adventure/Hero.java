package dev.minesla.rpg.kingdom.adventure;

import static dev.minesla.rpg.kingdom.world.Country.NEVARIA;
import static dev.minesla.rpg.kingdom.world.Country.SOLARIA;
import static dev.minesla.rpg.kingdom.world.Country.TROVALIA;
import static dev.minesla.rpg.kingdom.world.Country.UMBRALIA;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Os vinte aventureiros. Existem uma vez só em cada mundo. A aparência de cada um tem o nome {@code hero_<id>}. */
public enum Hero {
    // Iniciantes
    NILO("Nilo Vagalume", 12, Style.WARRIOR, TROVALIA, "minecraft:iron_sword", Manner.SHY),
    PIPA("Pipa Trovisco", 18, Style.STORM_MAGE, TROVALIA, "apprentice_lightning_staff", Manner.JOKER),
    TOMAS("Tomas Gelofino", 24, Style.ARCHER, NEVARIA, "minecraft:bow", Manner.SHY),
    JADE("Jade Turquesa", 32, Style.DUELIST, SOLARIA, "mithril_dagger", Manner.BOASTFUL),
    ORLO("Orlo Murmúrio", 40, Style.CLERIC, UMBRALIA, "apprentice_ice_staff", Manner.BRAVE),
    // Experientes
    BRUNA("Bruna Carvalhal", 52, Style.GUARDIAN, TROVALIA, "mithril_sword", Manner.BRAVE),
    KASIM("Kasim Falcão", 60, Style.ROGUE, SOLARIA, "mithril_dagger", Manner.JOKER),
    HELGA("Helga Machadazul", 68, Style.BERSERKER, NEVARIA, "mithril_battle_axe", Manner.GRUMPY),
    LENA("Lena Velafria", 78, Style.VOID_MAGE, UMBRALIA, "adept_void_staff", Manner.WISE),
    DARIO("Dario Estrelasul", 88, Style.LANCER, SOLARIA, "orichalcum_spear", Manner.BOASTFUL),
    YRSA("Yrsa Lobocinza", 98, Style.ARCHER, NEVARIA, "minecraft:bow", Manner.GRUMPY),
    // Veteranos
    MAGNUS("Magnus Trenobom", 115, Style.GUARDIAN, NEVARIA, "orichalcum_hammer", Manner.WISE),
    SIBILA("Sibila Vinhanegra", 135, Style.ROGUE, UMBRALIA, "nightfang", Manner.JOKER),
    RUFO("Rufo Faísca", 155, Style.STORM_MAGE, TROVALIA, "master_lightning_staff", Manner.GRUMPY),
    SAFIRA("Safira Duna", 178, Style.FIRE_MAGE, SOLARIA, "master_fire_staff", Manner.BOASTFUL),
    EDGAR("Edgar Corvonegro", 205, Style.DUELIST, UMBRALIA, "voidite_katana", Manner.WISE),
    // Lendários
    FREYA("Freya Coração de Gelo", 230, Style.ICE_MAGE, NEVARIA, "archmage_ice_staff", Manner.WISE),
    OTTO("Otto Punho de Trovão", 255, Style.BERSERKER, TROVALIA, "voidite_hammer", Manner.BRAVE),
    ZAIRA("Zaira, a Primeira Luz", 278, Style.LANCER, SOLARIA, "astralite_spear", Manner.BRAVE),
    VESPER("Vesper Sem Sombra", 300, Style.VOID_MAGE, UMBRALIA, "archmage_void_staff", Manner.GRUMPY);

    /** O jeito de falar. */
    public enum Manner {
        BRAVE, SHY, BOASTFUL, GRUMPY, WISE, JOKER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final String fullName;
    public final int level;
    public final Style style;
    public final Country home;
    public final Manner manner;
    private final String weapon;

    Hero(String fullName, int level, Style style, Country home, String weapon, Manner manner) {
        this.fullName = fullName;
        this.level = level;
        this.style = style;
        this.home = home;
        this.weapon = weapon;
        this.manner = manner;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Hero byId(String id) {
        for (Hero hero : values()) {
            if (hero.id().equals(id)) {
                return hero;
            }
        }
        return null;
    }

    public Component displayName() {
        return Component.literal(fullName);
    }

    /** O rank na guilda, que acompanha o nível. */
    public GuildRank rank() {
        return level < 20 ? GuildRank.F : level < 50 ? GuildRank.E : level < 75 ? GuildRank.D : level < 110 ? GuildRank.C
                : level < 160 ? GuildRank.B : level < 220 ? GuildRank.A : GuildRank.S;
    }

    /** Se os acessórios dele já cobrem a cabeça, então ele não usa elmo. */
    public boolean wearsHat() {
        return this != NILO && this != ORLO && this != BRUNA && this != MAGNUS;
    }

    /** Coroas por dia de contrato. */
    public int price() {
        return 30 + 2 * level;
    }

    public ItemStack weapon() {
        return item(weapon);
    }

    static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id.contains(":") ? net.minecraft.resources.ResourceLocation.parse(id) : Minesla.id(id)));
    }
}
