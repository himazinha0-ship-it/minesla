package dev.minesla.rpg.enchant;

import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

/**
 * Os 30 encantamentos do mod. O nível máximo e onde cada um entra estão nos dados, feitos por {@code tools/encantamentos.py}; aqui fica
 * quanto cada nível vale, que é também o número do texto.
 */
public enum Enchant {
    // Armas
    /** % do dano da arma por segundo. */
    BLEEDING(5, 6),
    EXECUTIONER(5, 5),
    FIRST_STRIKE(3, 20),
    BOSS_HUNTER(5, 3),
    LIFE_STEAL(3, 2),
    /** % com a fúria cheia. */
    FURY(5, 4),
    /** O efeito está no próprio JSON. */
    ARMOR_BREAKER(3, 10),
    /** % da energia máxima por acerto. */
    BREATH(3, 1),
    MASTERY(3, 8),
    // Cajados
    ARCANE_POWER(5, 4),
    THRIFT(5, 5),
    QUICK_CAST(3, 7),
    ECHO(3, 6),
    /** % da mana máxima. */
    SIPHON(3, 4),
    AMPLITUDE(3, 10),
    // Armaduras
    /** Corações por peça. */
    VITALITY(5, 1),
    /** Mana por peça. */
    RESERVOIR(5, 5),
    /** % por peça, dentro do limite de 50% da armadura. */
    ARCANE_RESISTANCE(5, 2),
    COUNTER(3, 10),
    LIGHT_STEP(3, 12),
    REGENERATION(3, 1),
    LAST_BREATH(3, 10),
    // Ferramentas e exploração
    PROSPECTOR(3, 10),
    APPRENTICE(5, 5),
    MERCENARY(3, 10),
    // Únicos
    PHOENIX(1, 40),
    REAPER(1, 60),
    METEOR(1, 100),
    VOID_STEP(1, 6),
    SOULMATE(1, 0);

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public final int maxLevel;
    private final int perLevel;
    private final ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, Minesla.id(name().toLowerCase(Locale.ROOT)));

    Enchant(int maxLevel, int perLevel) {
        this.maxLevel = maxLevel;
        this.perLevel = perLevel;
    }

    public ResourceKey<Enchantment> key() {
        return key;
    }

    public String id() {
        return key.location().getPath();
    }

    /** Os de um nível só: vêm de bosses de missão rank A e S, e cada item aceita um. */
    public boolean isUnique() {
        return maxLevel == 1;
    }

    public int value(int level) {
        return perLevel * level;
    }

    /** O mesmo valor como fração: 25% é 0,25. */
    public float share(int level) {
        return value(level) / 100F;
    }

    /** O nível no item, ou 0. Livros não contam. */
    public int level(@Nullable ItemStack stack) {
        ItemEnchantments all = stack == null ? null : stack.get(DataComponents.ENCHANTMENTS);
        if (all != null) {
            for (Holder<Enchantment> each : all.keySet()) {
                if (each.is(key)) {
                    return all.getLevel(each);
                }
            }
        }
        return 0;
    }

    /** O maior nível entre as peças vestidas: peças repetidas não somam. */
    public int worn(LivingEntity entity) {
        int best = 0;
        for (EquipmentSlot slot : ARMOR) {
            best = Math.max(best, level(entity.getItemBySlot(slot)));
        }
        return best;
    }

    /** A soma das peças vestidas. */
    public int total(LivingEntity entity) {
        int sum = 0;
        for (EquipmentSlot slot : ARMOR) {
            sum += level(entity.getItemBySlot(slot));
        }
        return sum;
    }

    public Component description(int level) {
        return Component.translatable("enchantment.minesla." + id() + ".desc", value(level));
    }

    public Component place() {
        return Component.translatable("enchantment.minesla." + id() + ".place");
    }

    public static @Nullable Enchant byId(String id) {
        for (Enchant each : values()) {
            if (each.id().equals(id)) {
                return each;
            }
        }
        return null;
    }
}
