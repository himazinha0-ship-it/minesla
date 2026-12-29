package dev.minesla.rpg.bestiary;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.magic.SpellDamageSource;
import dev.minesla.rpg.registry.ModTags;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** O que fere mais uma criatura: uma escola de magia ou um jeito de bater. As armas de cada jeito estão em {@code minesla:strike/<jeito>}. */
public enum Weakness implements StringRepresentable {
    FIRE(School.FIRE),
    ICE(School.ICE),
    LIGHTNING(School.LIGHTNING),
    VOID(School.VOID),
    SLASH(null),
    PIERCE(null),
    CRUSH(null);

    public static final Codec<Weakness> CODEC = StringRepresentable.fromEnum(Weakness::values);

    private final String id = name().toLowerCase(Locale.ROOT);
    private final @Nullable School school;
    private final TagKey<Item> weapons = ModTags.item("strike/" + id);

    Weakness(@Nullable School school) {
        this.school = school;
    }

    /** Flechas e tridentes arremessados perfuram; magias só contam pela escola. */
    public boolean matches(DamageSource source) {
        if (source instanceof SpellDamageSource spell) {
            return school != null && spell.school() == school;
        }
        if (school != null || source.is(MagicService.SPELL_DAMAGE)) {
            return false;
        }
        if (source.getDirectEntity() instanceof Projectile) {
            return this == PIERCE;
        }
        ItemStack weapon = source.getWeaponItem();
        return weapon != null && weapon.is(weapons);
    }

    public ResourceLocation icon() {
        return Minesla.id("textures/gui/bestiary/" + id + ".png");
    }

    public Component displayName() {
        return Component.translatable("bestiary.minesla.weakness." + id);
    }

    public Component description() {
        return Component.translatable("bestiary.minesla.weakness." + id + ".desc");
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
