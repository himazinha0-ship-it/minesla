package dev.minesla.rpg.artifact;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * O que foi sorteado em um artefato e quanto ele já subiu. Imutável, guardado no item e mudado só pelo servidor.
 *
 * @param luck sorte do status principal, de 0,85 a 1
 * @param xp   XP dentro do nível atual
 */
public record Artifact(ArtifactQuality quality, ArtifactStat main, double luck, List<Sub> subs, int level, int xp) {
    /** A cada tantos níveis, um substatus ganha o valor inicial dele de novo. */
    public static final int STEP_LEVELS = 3;
    private static final int TOP_LEVEL = 15;
    private static final double WORST_LUCK = 0.85;
    /** Parte do status principal que já existe no nível 1. */
    private static final double START = 0.2;
    /** Parte do XP gasto em um artefato que passa para quem o consome. */
    private static final double RECYCLED = 0.8;

    /** @param base valor no nível 1; cada passo soma {@code base} de novo, sem dobrar o que já dobrou */
    public record Sub(ArtifactStat stat, double base, int steps) {
        static final Codec<Sub> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ArtifactStat.CODEC.fieldOf("stat").forGetter(Sub::stat),
                Codec.DOUBLE.fieldOf("base").forGetter(Sub::base),
                Codec.intRange(0, TOP_LEVEL).optionalFieldOf("steps", 0).forGetter(Sub::steps)
        ).apply(instance, Sub::new));

        public double value() {
            return stat.cap(base * (1 + steps));
        }
    }

    public static final Codec<Artifact> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ArtifactQuality.CODEC.fieldOf("quality").forGetter(Artifact::quality),
            ArtifactStat.CODEC.fieldOf("main").forGetter(Artifact::main),
            Codec.doubleRange(0, 1).fieldOf("luck").forGetter(Artifact::luck),
            Sub.CODEC.listOf(0, 5).fieldOf("subs").forGetter(Artifact::subs),
            Codec.intRange(1, TOP_LEVEL).fieldOf("level").forGetter(Artifact::level),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("xp").forGetter(Artifact::xp)
    ).apply(instance, Artifact::new));
    public static final StreamCodec<ByteBuf, Artifact> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public Artifact {
        subs = List.copyOf(subs);
    }

    public static Artifact roll(ArtifactSet set, ArtifactSlot slot, ArtifactQuality quality, RandomSource random) {
        ArtifactStat main = Util.getRandom(slot.mains(set), random);
        Set<ArtifactStat> left = EnumSet.allOf(ArtifactStat.class);
        left.remove(main);
        int count = Mth.nextInt(random, quality.fewestSubs, quality.mostSubs);
        List<Sub> subs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ArtifactStat stat = Util.getRandom(List.copyOf(left), random);
            left.remove(stat);
            subs.add(new Sub(stat, Mth.lerp(random.nextDouble(), stat.low, stat.high) * quality.subPower, 0));
        }
        return new Artifact(quality, main, Mth.lerp(random.nextDouble(), WORST_LUCK, 1), subs, 1, 0);
    }

    public double mainValue() {
        double grown = START + (1 - START) * (level - 1) / (TOP_LEVEL - 1);
        return main.cap(main.main * quality.mainPower * luck * grown);
    }

    public boolean isMaxLevel() {
        return level >= quality.maxLevel;
    }

    /** XP para sair de {@code level} e chegar ao próximo. Um lendário pede 2.660 até o nível 15. */
    public static int xpToNext(int level) {
        return 40 + 20 * level;
    }

    /** O que falta para o próximo nível, ou 0 no máximo. */
    public int missing() {
        return isMaxLevel() ? 0 : xpToNext(level) - xp;
    }

    /** XP que este artefato dá a outro. */
    public int worth() {
        int spent = xp;
        for (int below = 1; below < level; below++) {
            spent += xpToNext(below);
        }
        return quality.worth + (int) (spent * RECYCLED);
    }

    public Artifact withXp(int amount, RandomSource random) {
        int newLevel = level;
        long newXp = (long) xp + Math.max(0, amount);
        List<Sub> grown = new ArrayList<>(subs);
        while (newLevel < quality.maxLevel && newXp >= xpToNext(newLevel)) {
            newXp -= xpToNext(newLevel);
            newLevel++;
            if (newLevel % STEP_LEVELS == 0 && !grown.isEmpty()) {
                int lucky = random.nextInt(grown.size());
                Sub sub = grown.get(lucky);
                grown.set(lucky, new Sub(sub.stat, sub.base, sub.steps + 1));
            }
        }
        return new Artifact(quality, main, luck, grown, newLevel, newLevel == quality.maxLevel ? 0 : (int) newXp);
    }
}
