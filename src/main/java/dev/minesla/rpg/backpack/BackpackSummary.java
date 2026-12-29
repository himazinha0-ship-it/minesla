package dev.minesla.rpg.backpack;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * O que o texto do item mostra sem perguntar ao servidor.
 *
 * @param upgraded se há algum chip, que torna a mochila largada indestrutível
 */
public record BackpackSummary(int used, int size, boolean upgraded, List<Line> lines) {
    private static final int SHOWN = 5;

    public record Line(Component name, int count) {
        static final Codec<Line> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("name").forGetter(Line::name), Codec.INT.fieldOf("count").forGetter(Line::count)).apply(instance, Line::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Line> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Line::name, ByteBufCodecs.VAR_INT, Line::count, Line::new);
    }

    public static final Codec<BackpackSummary> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("used").forGetter(BackpackSummary::used), Codec.INT.fieldOf("size").forGetter(BackpackSummary::size),
            Codec.BOOL.fieldOf("upgraded").forGetter(BackpackSummary::upgraded),
            Line.CODEC.listOf().fieldOf("lines").forGetter(BackpackSummary::lines)).apply(instance, BackpackSummary::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackSummary> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackSummary::used, ByteBufCodecs.VAR_INT, BackpackSummary::size, ByteBufCodecs.BOOL, BackpackSummary::upgraded,
            Line.STREAM_CODEC.apply(ByteBufCodecs.list()), BackpackSummary::lines, BackpackSummary::new);

    static BackpackSummary of(Backpack backpack) {
        List<ItemStack> items = backpack.items.stream().filter(stack -> !stack.isEmpty()).toList();
        return new BackpackSummary(items.size(), backpack.size(), backpack.modules.stream().anyMatch(module -> !module.chip.isEmpty()),
                items.stream().limit(SHOWN).map(stack -> new Line(stack.getHoverName(), stack.getCount())).toList());
    }
}
