package dev.minesla.rpg.combat;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.skill.GroundSlamCast;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.StormDashCast;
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
    STORM_DASH(45, 160, 16, StormDashCast::new);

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
