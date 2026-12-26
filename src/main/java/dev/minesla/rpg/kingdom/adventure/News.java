package dev.minesla.rpg.kingdom.adventure;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * Algo que aconteceu no mundo, para o quadro das praças.
 *
 * @param args o que entra no texto; com {@code #} na frente, uma chave de tradução
 */
public record News(long day, String key, List<String> args) {
    public Component text() {
        return Component.translatable("news.minesla." + key, args.stream()
                .map(arg -> arg.startsWith("#") ? Component.translatable(arg.substring(1)) : Component.literal(arg)).toArray());
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("day", day);
        tag.putString("key", key);
        ListTag list = new ListTag();
        args.forEach(arg -> list.add(StringTag.valueOf(arg)));
        tag.put("args", list);
        return tag;
    }

    static News load(CompoundTag tag) {
        return new News(tag.getLong("day"), tag.getString("key"), tag.getList("args", Tag.TAG_STRING).stream().map(Tag::getAsString).toList());
    }
}
