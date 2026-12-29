package dev.minesla.rpg.combat;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.skill.ArcaneBladeCast;
import dev.minesla.rpg.combat.skill.ArcaneGazeCast;
import dev.minesla.rpg.combat.skill.AshHarvestCast;
import dev.minesla.rpg.combat.skill.AstralFangsCast;
import dev.minesla.rpg.combat.skill.BackstabCast;
import dev.minesla.rpg.combat.skill.BladeRushCast;
import dev.minesla.rpg.combat.skill.DragonBreathCast;
import dev.minesla.rpg.combat.skill.FissureCast;
import dev.minesla.rpg.combat.skill.ForgeHeartCast;
import dev.minesla.rpg.combat.skill.GroundSlamCast;
import dev.minesla.rpg.combat.skill.HorizonCast;
import dev.minesla.rpg.combat.skill.ImpaleCast;
import dev.minesla.rpg.combat.skill.KingsRuinCast;
import dev.minesla.rpg.combat.skill.QuakeCast;
import dev.minesla.rpg.combat.skill.ReapCast;
import dev.minesla.rpg.combat.skill.RitualCast;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.StormDashCast;
import dev.minesla.rpg.combat.skill.SwordWaveCast;
import dev.minesla.rpg.combat.skill.UndertowCast;
import dev.minesla.rpg.combat.skill.VoidRiftCast;
import dev.minesla.rpg.combat.skill.WhirlwindCast;
import dev.minesla.rpg.registry.ModTags;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Habilidade de cada tipo de arma. As armas são escolhidas pela tag {@code minesla:skill/<nome>}. */
public enum WeaponSkill {
    WHIRLWIND(40, 120, 16, WhirlwindCast::new),
    GROUND_SLAM(50, 200, 20, GroundSlamCast::new),
    STORM_DASH(45, 160, 16, StormDashCast::new),
    BACKSTAB(35, 100, 9, BackstabCast::new),
    BLADE_RUSH(40, 120, 12, BladeRushCast::new),
    FISSURE(50, 180, 20, FissureCast::new),
    QUAKE(60, 240, 24, QuakeCast::new),
    SWORD_WAVE(50, 180, 24, SwordWaveCast::new),
    IMPALE(40, 140, 15, ImpaleCast::new),
    REAP(45, 160, 17, ReapCast::new),
    // Armas dos bosses.
    KINGS_RUIN(60, 220, 26, KingsRuinCast::new),
    ARCANE_GAZE(50, 200, 30, ArcaneGazeCast::new),
    ARCANE_BLADE(40, 120, 12, ArcaneBladeCast::new),
    FORGE_HEART(60, 240, 26, ForgeHeartCast::new),
    ASH_HARVEST(50, 180, 18, AshHarvestCast::new),
    RITUAL(20, 400, 14, RitualCast::new),
    HORIZON(45, 180, 14, HorizonCast::new),
    VOID_RIFT(50, 220, 16, VoidRiftCast::new),
    ASTRAL_FANGS(40, 120, 16, AstralFangsCast::new),
    DRAGON_BREATH(60, 260, 34, DragonBreathCast::new),
    UNDERTOW(55, 220, 22, UndertowCast::new);

    private static final IntFunction<WeaponSkill> BY_ID =
            ByIdMap.continuous(WeaponSkill::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, WeaponSkill> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, WeaponSkill::ordinal);

    private final String name = name().toLowerCase(Locale.ROOT);
    private final TagKey<Item> weapons = ModTags.item("skill/" + name);
    private final float cost;
    private final int cooldown;
    private final int duration;
    private final Supplier<SkillCast> cast;

    WeaponSkill(float cost, int cooldown, int duration, Supplier<SkillCast> cast) {
        this.cost = cost;
        this.cooldown = cooldown;
        this.duration = duration;
        this.cast = cast;
    }

    public static @Nullable WeaponSkill of(ItemStack weapon) {
        for (WeaponSkill skill : values()) {
            if (weapon.is(skill.weapons)) {
                return skill;
            }
        }
        return null;
    }

    /** Nome da animação, do ícone e da tag. */
    public String id() {
        return name;
    }

    public float cost() {
        return cost;
    }

    public int cooldown() {
        return cooldown;
    }

    /** Ticks em que o jogador fica preso à habilidade. */
    public int duration() {
        return duration;
    }

    SkillCast newCast() {
        return cast.get();
    }

    public Component displayName() {
        return Component.translatable("skill.minesla." + name);
    }

    public Component description() {
        return Component.translatable("skill.minesla." + name + ".desc");
    }

    public ResourceLocation icon() {
        return Minesla.id("textures/gui/skill/" + name + ".png");
    }
}
