package dev.minesla.rpg.bestiary;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** Os capítulos do Bestiário, na ordem das abas. */
public enum Chapter implements StringRepresentable {
    OVERWORLD("minecraft:zombie_head"),
    BEYOND("minecraft:wither_skeleton_skull"),
    NEVARIA("minecraft:blue_ice"),
    TROVALIA("minecraft:lightning_rod"),
    SOLARIA("minecraft:sunflower"),
    UMBRALIA("minecraft:amethyst_cluster"),
    CINDARIA("minecraft:magma_block"),
    ESTELARIA("minesla:star_fruit"),
    DUNGEONS("minesla:war_core"),
    BOSSES("minesla:kings_ruin");

    public static final Codec<Chapter> CODEC = StringRepresentable.fromEnum(Chapter::values);

    private final String id = name().toLowerCase(Locale.ROOT);
    private final ResourceLocation icon;

    Chapter(String icon) {
        this.icon = ResourceLocation.parse(icon);
    }

    public ItemStack icon() {
        return BuiltInRegistries.ITEM.get(icon).getDefaultInstance();
    }

    public Component displayName() {
        return Component.translatable("bestiary.minesla.chapter." + id);
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
