package dev.minesla.rpg.gear;

import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/** O buff especial das quatro peças: um jeito de lutar, além dos atributos. Quem aplica cada um é {@link SetPowerEvents}. */
public record SetPower(Kind kind, int percent) {
    public enum Kind {
        /** Roll, parry e habilidades gastam menos energia. */
        ENDURANCE,
        /** Magias gastam menos mana. */
        THRIFT,
        /** Magias recarregam mais rápido. */
        HASTE,
        /** Habilidades de arma ferem mais. */
        SKILL,
        /** Fere mais quem está abaixo da metade da vida. */
        EXECUTE,
        /** Todo terceiro golpe corpo a corpo é um crítico, com este tanto a mais de dano. */
        COMBO,
        /** Toda terceira magia sai mais forte. */
        SPELL_COMBO,
        /** Incendeia, e fere mais quem está em chamas. */
        BURN,
        /** Cura uma parte do dano causado. */
        LEECH,
        /** Devolve uma parte do golpe a quem bateu de perto. */
        THORNS,
        /** Recebe menos dano com pouca vida. */
        LAST_STAND,
        /** Uma parte do dano sai da mana. */
        MANA_SHIELD,
        /** Um parry perfeito cura. */
        PARRY_HEAL
    }

    /** De 0 a 1, quanto o conjunto que a criatura veste dá deste buff. */
    public static float strength(LivingEntity entity, Kind kind) {
        SetArmorItem worn = ArmorSet.worn(entity);
        return worn != null && worn.tiers().power().kind == kind ? worn.tiers().power().percent / 100F : 0;
    }

    public Component description() {
        return Component.translatable(Minesla.MOD_ID + ".set_power." + kind.name().toLowerCase(Locale.ROOT), percent);
    }
}
