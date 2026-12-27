package dev.minesla.rpg.dungeon.quest;

import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.mob.MobKind;
import java.util.List;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Os mobs das dungeons de missão: os das seis dungeons do mundo, misturados e ajustados à força do rank. */
public final class QuestCrew {
    /** Vida e dano médios de um mob, do rank E ao S. */
    private static final double[] HEALTH = {22, 34, 50, 70, 100, 135};
    private static final double[] DAMAGE = {3.5, 5.5, 8, 11, 15, 20};

    private QuestCrew() {}

    /** Os mobs que as salas daquela dungeon chamam. */
    public static List<MobKind> of(DungeonTheme theme) {
        return switch (theme) {
            case RUSTED_MINE -> List.of(MobKind.GRAVEDIGGER, MobKind.BONE_CRAWLER, MobKind.GRAVE_SOLDIER, MobKind.LIVING_SPARK);
            case GOBLIN_DEN -> List.of(MobKind.HOMUNCULUS, MobKind.BONE_CRAWLER, MobKind.FLAGELLANT);
            case ROTTEN_GARDEN -> List.of(MobKind.HOMUNCULUS, MobKind.WAILING_SOUL, MobKind.DEVOURER, MobKind.GRAVEDIGGER);
            case CONDEMNED_PRISON -> List.of(MobKind.FLAGELLANT, MobKind.GRAVE_SOLDIER, MobKind.WAILING_SOUL, MobKind.ENCHANTED_ARMOR);
            case FROZEN_VAULT -> List.of(MobKind.ENCHANTED_ARMOR, MobKind.CRYSTAL_CRAB, MobKind.WAILING_SOUL, MobKind.LOST_ASTRONOMER);
            case SILK_NEST -> List.of(MobKind.BONE_CRAWLER, MobKind.DEVOURER, MobKind.RIFT_WEAVER, MobKind.CRYSTAL_CRAB);
            case IRON_ARSENAL -> List.of(MobKind.ENCHANTED_ARMOR, MobKind.INFERNAL_SMITH, MobKind.VOID_SENTINEL, MobKind.EMBER_HOUND);
            case SUNKEN_TEMPLE -> List.of(MobKind.CRYSTAL_CRAB, MobKind.SERPENT_HATCHLING, MobKind.WANDERING_EYE, MobKind.CORRUPTED_APPRENTICE);
            case STORM_CITADEL -> List.of(MobKind.CELESTIAL_AUTOMATON, MobKind.LIVING_SPARK, MobKind.VOID_SENTINEL, MobKind.CHARRED_GARGOYLE);
            case CRIMSON_MANOR -> List.of(MobKind.FLAGELLANT, MobKind.LIVING_GRIMOIRE, MobKind.ASH_ACOLYTE, MobKind.CHARRED_GARGOYLE);
            case CLOCKWORK_RELIQUARY -> List.of(MobKind.CELESTIAL_AUTOMATON, MobKind.WALKING_CENSER, MobKind.LOST_ASTRONOMER, MobKind.ENCHANTED_ARMOR);
            case ECLIPSE_SANCTUM -> List.of(MobKind.VOID_SENTINEL, MobKind.WANDERING_EYE, MobKind.RIFT_WEAVER, MobKind.SERPENT_HATCHLING);
            default -> MobKind.of(theme);
        };
    }

    /** Põe o mob na força do rank, sem mudar quem é forte e quem é fraco entre eles. */
    public static void fit(DungeonMob mob, DungeonTheme theme) {
        if (!theme.isQuest()) {
            return;
        }
        int step = theme.rank().ordinal() - 1;
        List<MobKind> home = MobKind.of(mob.kind().home());
        scale(mob.getAttribute(Attributes.MAX_HEALTH), HEALTH[step] / home.stream().mapToDouble(MobKind::health).average().orElseThrow());
        scale(mob.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE[step] / home.stream().mapToDouble(MobKind::damage).average().orElseThrow());
        mob.setHealth(mob.getMaxHealth());
    }

    private static void scale(AttributeInstance attribute, double factor) {
        attribute.setBaseValue(attribute.getBaseValue() * factor);
    }
}
