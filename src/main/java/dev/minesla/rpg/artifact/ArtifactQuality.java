package dev.minesla.rpg.artifact;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Raridade. Os níveis máximos são pedido do Ever; a força e a quantidade de substatus são escolha nossa. */
public enum ArtifactQuality implements StringRepresentable {
    COMMON(3, 0.7, 0.5, 3, 3, 100, 0xD8D8E0),
    RARE(5, 0.8, 0.7, 3, 4, 200, 0x5CB4FF),
    EPIC(10, 0.9, 0.85, 4, 5, 400, 0xC77DFF),
    LEGENDARY(15, 1, 1, 5, 5, 800, 0xFFB640);

    public static final Codec<ArtifactQuality> CODEC = StringRepresentable.fromEnum(ArtifactQuality::values);

    private final String name = name().toLowerCase(Locale.ROOT);
    public final int maxLevel;
    final double mainPower;
    final double subPower;
    final int fewestSubs;
    final int mostSubs;
    /** XP que ele dá quando é gasto em outro artefato. */
    final int worth;
    public final int color;

    ArtifactQuality(int maxLevel, double mainPower, double subPower, int fewestSubs, int mostSubs, int worth, int color) {
        this.maxLevel = maxLevel;
        this.mainPower = mainPower;
        this.subPower = subPower;
        this.fewestSubs = fewestSubs;
        this.mostSubs = mostSubs;
        this.worth = worth;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("artifact_quality.minesla." + name).withColor(color);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
