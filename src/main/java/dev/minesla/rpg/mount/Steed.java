package dev.minesla.rpg.mount;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;

/**
 * Uma montaria domada, como fica guardada no jogador. A criatura no mundo é só a aparência dela.
 *
 * @param name   vazio usa o nome da espécie
 * @param health de 0 a 1
 * @param rest   instante do mundo até o qual ela descansa depois de cair
 */
public record Steed(UUID id, MountKind kind, String name, int level, int xp, float health, long rest) {
    public static final int MAX_LEVEL = 30;
    public static final int MAX_NAME = 24;
    /** Níveis em que ela evolui. */
    private static final int[] FORMS = {10, 20};

    public static final Codec<Steed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Steed::id),
            MountKind.CODEC.fieldOf("kind").forGetter(Steed::kind),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Steed::name),
            Codec.intRange(1, MAX_LEVEL).fieldOf("level").forGetter(Steed::level),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("xp").forGetter(Steed::xp),
            Codec.floatRange(0, 1).fieldOf("health").forGetter(Steed::health),
            Codec.LONG.optionalFieldOf("rest", 0L).forGetter(Steed::rest)
    ).apply(instance, Steed::new));

    public static Steed fresh(MountKind kind) {
        return new Steed(UUID.randomUUID(), kind, "", 1, 0, 1, 0);
    }

    public static int xpToNext(int level) {
        return 60 + 25 * level;
    }

    /** 1, 2 ou 3. */
    public static int form(int level) {
        int form = 1;
        for (int from : FORMS) {
            form += level >= from ? 1 : 0;
        }
        return form;
    }

    /** O nível da próxima evolução, ou 0 na última forma. */
    public static int nextForm(int level) {
        int form = form(level);
        return form > FORMS.length ? 0 : FORMS[form - 1];
    }

    public Component displayName() {
        return name.isEmpty() ? Component.translatable("entity.minesla." + kind.id()) : Component.literal(name);
    }

    public Steed withXp(int amount) {
        int newLevel = level;
        int newXp = xp + Math.max(0, amount);
        while (newLevel < MAX_LEVEL && newXp >= xpToNext(newLevel)) {
            newXp -= xpToNext(newLevel);
            newLevel++;
        }
        return new Steed(id, kind, name, newLevel, newLevel == MAX_LEVEL ? 0 : newXp, health, rest);
    }

    public Steed withLevel(int newLevel) {
        return new Steed(id, kind, name, Math.clamp(newLevel, 1, MAX_LEVEL), 0, health, rest);
    }

    public Steed withName(String newName) {
        return new Steed(id, kind, newName, level, xp, health, rest);
    }

    public Steed withHealth(float newHealth) {
        return new Steed(id, kind, name, level, xp, Float.isFinite(newHealth) ? Math.clamp(newHealth, 0F, 1F) : 1, rest);
    }

    /** Caída: volta com a vida cheia quando o descanso acabar. */
    public Steed resting(long until) {
        return new Steed(id, kind, name, level, xp, 1, until);
    }
}
