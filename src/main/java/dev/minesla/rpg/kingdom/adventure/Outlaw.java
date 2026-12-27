package dev.minesla.rpg.kingdom.adventure;

import static dev.minesla.rpg.kingdom.world.Country.NEVARIA;
import static dev.minesla.rpg.kingdom.world.Country.SOLARIA;
import static dev.minesla.rpg.kingdom.world.Country.TROVALIA;
import static dev.minesla.rpg.kingdom.world.Country.UMBRALIA;

import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Os doze procurados. Cada um tem um golpe que ninguém mais tem. A aparência tem o nome {@code outlaw_<id>}. */
public enum Outlaw {
    DEDOLEVE("Beto Dedoleve", GuildRank.D, 30, Style.ROGUE, TROVALIA, "minecraft:iron_sword", Moves.fan(BossShot.Kind.SPARK_ARROW, 3, 10, 0.6F)),
    CORTAVENTO("Ragna Cortavento", GuildRank.D, 45, Style.DUELIST, NEVARIA, "mithril_sword", Moves.fan(BossShot.Kind.ICE, 5, 16, 0.55F)),
    ESCORPIAO("Nadir Escorpião", GuildRank.C, 62, Style.LANCER, SOLARIA, "mithril_spear", Moves.line(Hazard.Kind.FIRE_PILLAR, 5, 0.9F)),
    COVEIRO("Mordan, o Coveiro", GuildRank.C, 75, Style.WARRIOR, UMBRALIA, "mithril_scythe", Moves.line(Hazard.Kind.TOMBSTONE, 6, 1)),
    CURTOCIRCUITO("Greta Curto-Circuito", GuildRank.C, 90, Style.STORM_MAGE, TROVALIA, "adept_lightning_staff",
            Moves.fan(BossShot.Kind.LIGHTNING, 8, 45, 0.6F)),
    AVALANCHE("Ulf Avalanche", GuildRank.B, 115, Style.BERSERKER, NEVARIA, "orichalcum_battle_axe", Moves.both(Moves.leapSlam(1.5F),
            Moves.ring(Hazard.Kind.STAR, 6, 4, 0.8F))),
    MIRAGEM("Yasmin Miragem", GuildRank.B, 135, Style.ROGUE, SOLARIA, "solar_scimitar", Moves.both(Moves.ambush(1.3F), Moves.mark(Hazard.Kind.FIRE_PILLAR, 1, 0.9F))),
    MARIONETE("Balthus Marionete", GuildRank.B, 155, Style.VOID_MAGE, UMBRALIA, "master_void_staff", Moves.mark(Hazard.Kind.VOID_RIFT, 1, 0.5F)),
    MARTELO("Kragg Meio-Martelo", GuildRank.A, 185, Style.GUARDIAN, TROVALIA, "orichalcum_hammer", Moves.line(Hazard.Kind.FISSURE, 7, 0.45F)),
    INCENDIO("Khalil Incêndio", GuildRank.A, 215, Style.FIRE_MAGE, SOLARIA, "master_fire_staff", Moves.ring(Hazard.Kind.FIRE_PILLAR, 10, 4.5, 1)),
    VIUVA("Selene, a Viúva Branca", GuildRank.S, 260, Style.ICE_MAGE, NEVARIA, "archmage_ice_staff", Moves.both(Moves.fan(BossShot.Kind.ICE, 12, 30, 0.6F),
            Moves.mark(Hazard.Kind.STAR, 3, 0.9F))),
    NINGUEM("Ninguém", GuildRank.S, 295, Style.DUELIST, UMBRALIA, "voidite_katana", Moves.both(Moves.ambush(1.7F), Moves.ring(Hazard.Kind.ARCANE_RUNE, 8, 3.2, 0.8F)));

    public final String fullName;
    public final GuildRank rank;
    public final int level;
    public final Style style;
    public final Country home;
    final FightMove signature;
    private final String weapon;

    Outlaw(String fullName, GuildRank rank, int level, Style style, Country home, String weapon, FightMove signature) {
        this.fullName = fullName;
        this.rank = rank;
        this.level = level;
        this.style = style;
        this.home = home;
        this.weapon = weapon;
        this.signature = signature;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Outlaw byId(String id) {
        for (Outlaw outlaw : values()) {
            if (outlaw.id().equals(id)) {
                return outlaw;
            }
        }
        return null;
    }

    /** A missão que pede a cabeça dele. */
    public String contract() {
        return "contract_" + id();
    }

    public Component displayName() {
        return Component.literal(fullName);
    }

    public ItemStack weapon() {
        return Hero.item(weapon);
    }
}
