package dev.minesla.rpg.artifact;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Os artefatos equipados, os bônus deles e o sorteio dos baús. */
public final class Artifacts {
    public static final int SLOTS = ArtifactSlot.values().length;
    public static final List<ItemStack> NONE = Collections.nCopies(SLOTS, ItemStack.EMPTY);
    public static final Codec<List<ItemStack>> CODEC = ItemStack.OPTIONAL_CODEC.listOf(SLOTS, SLOTS);
    public static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STREAM_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(SLOTS));

    private Artifacts() {}

    /** Um por lugar, na ordem de {@link ArtifactSlot}. As pilhas não devem ser alteradas. */
    public static List<ItemStack> worn(Player player) {
        return player.getData(ModAttachments.ARTIFACTS);
    }

    public static void wear(ServerPlayer player, List<ItemStack> stacks) {
        if (!ItemStack.listMatches(worn(player), stacks)) {
            player.setData(ModAttachments.ARTIFACTS, stacks.stream().map(ItemStack::copy).toList());
            applyModifiers(player);
        }
    }

    public static int pieces(List<ItemStack> worn, ArtifactSet set) {
        int count = 0;
        for (ItemStack stack : worn) {
            if (stack.getItem() instanceof ArtifactItem item && item.set() == set) {
                count++;
            }
        }
        return count;
    }

    static boolean hasFour(Player player, ArtifactSet set) {
        return pieces(worn(player), set) >= 4;
    }

    /** Tudo somado: principais, substatus e bônus de conjunto que são só números. */
    static Map<ArtifactStat, Double> totals(List<ItemStack> worn) {
        Map<ArtifactStat, Double> totals = new EnumMap<>(ArtifactStat.class);
        for (ItemStack stack : worn) {
            Artifact artifact = ArtifactItem.data(stack);
            if (artifact != null) {
                totals.merge(artifact.main(), artifact.mainValue(), Double::sum);
                artifact.subs().forEach(sub -> totals.merge(sub.stat(), sub.value(), Double::sum));
            }
        }
        for (ArtifactSet set : ArtifactSet.values()) {
            int pieces = pieces(worn, set);
            if (pieces >= 2) {
                set.two.forEach((stat, value) -> totals.merge(stat, value, Double::sum));
            }
            if (pieces >= 4) {
                set.four.forEach((stat, value) -> totals.merge(stat, value, Double::sum));
            }
        }
        return totals;
    }

    /** São permanentes pelo mesmo motivo dos pontos: a vida salva é lida antes do evento de entrada. */
    public static void applyModifiers(ServerPlayer player) {
        Map<ArtifactStat, Double> totals = totals(worn(player));
        for (ArtifactStat stat : ArtifactStat.values()) {
            AttributeInstance instance = player.getAttribute(stat.attribute());
            if (instance == null) {
                continue;
            }
            Double total = totals.get(stat);
            if (total == null) {
                instance.removeModifier(stat.modifierId());
            } else {
                instance.addOrReplacePermanentModifier(new AttributeModifier(stat.modifierId(), total, stat.operation));
            }
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    // Sorteio

    public static ItemStack create(ArtifactSet set, ArtifactSlot slot, Artifact artifact) {
        ItemStack stack = ModItems.artifact(set, slot).getDefaultInstance();
        stack.set(ModComponents.ARTIFACT, artifact);
        return stack;
    }

    public static ItemStack random(RandomSource random, ArtifactQuality quality) {
        ArtifactSet set = Util.getRandom(ArtifactSet.values(), random);
        ArtifactSlot slot = Util.getRandom(ArtifactSlot.values(), random);
        return create(set, slot, Artifact.roll(set, slot, quality, random));
    }

    /**
     * O que um jogador ganha ao completar uma dungeon de missão. Lendários só a partir do rank A, e de 2 a 4 garantidos
     * no S (pedido do Ever); as outras chances são escolha nossa.
     */
    public static List<ItemStack> forDungeon(RandomSource random, GuildRank rank) {
        return switch (rank) {
            case F -> some(random, 1, 1, 85, 15, 0, 0);
            case E -> some(random, 1, 1, 70, 30, 0, 0);
            case D -> some(random, 1, 2, 45, 45, 10, 0);
            case C -> some(random, 1, 2, 20, 55, 25, 0);
            case B -> some(random, 2, 3, 0, 55, 45, 0);
            case A -> some(random, 2, 3, 0, 30, 50, 20);
            case S -> {
                List<ItemStack> found = some(random, 2, 4, 0, 0, 0, 100);
                found.add(random(random, ArtifactQuality.EPIC));
                yield found;
            }
        };
    }

    /** @param chances em %, na ordem de {@link ArtifactQuality} */
    private static List<ItemStack> some(RandomSource random, int low, int high, int... chances) {
        List<ItemStack> found = new ArrayList<>();
        int count = Mth.nextInt(random, low, high);
        for (int i = 0; i < count; i++) {
            int roll = random.nextInt(100);
            int quality = 0;
            while (roll >= chances[quality]) {
                roll -= chances[quality++];
            }
            found.add(random(random, ArtifactQuality.values()[quality]));
        }
        return found;
    }
}
