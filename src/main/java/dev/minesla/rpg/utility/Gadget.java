package dev.minesla.rpg.utility;

import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Os itens utilitários: vendidos nas lojas, feitos na bancada ou achados nos bolsos e nas gavetas dos outros. */
public enum Gadget {
    /** Abre trancas comuns. Pode quebrar. */
    LOCKPICK(14, 16, Rarity.COMMON),
    /** Abre qualquer tranca, uma vez. */
    ARCANE_KEY(2, 16, Rarity.RARE),
    /** Tranca uma porta ou um baú do jogador. */
    PADLOCK(6, 16, Rarity.COMMON),
    /** Some de vista e faz todos perderem o rastro. */
    SMOKE_BOMB(10, 16, Rarity.COMMON),
    /** Faz todos olharem para outro lado. */
    NOISE_MAKER(12, 16, Rarity.COMMON),
    /** Passos sem barulho. */
    FELT_BOOTS(4, 1, Rarity.UNCOMMON),
    /** Puxa até um bloco. */
    GRAPPLING_HOOK(3, 1, Rarity.UNCOMMON),
    /** Cura fora da correria. */
    BANDAGE(14, 16, Rarity.COMMON),
    /** Leva para casa. */
    RETURN_SCROLL(6, 16, Rarity.UNCOMMON),
    /** Conserta o que está na outra mão. */
    REPAIR_KIT(6, 16, Rarity.UNCOMMON);

    private static final int HOOK_USES = 160;

    private final String id = name().toLowerCase(Locale.ROOT);
    /** Peso no sorteio do que as pessoas têm. */
    private final int weight;
    private final int stack;
    private final Rarity rarity;

    Gadget(int weight, int stack, Rarity rarity) {
        this.weight = weight;
        this.stack = stack;
        this.rarity = rarity;
    }

    public String id() {
        return id;
    }

    public Item create(Item.Properties properties) {
        properties.rarity(rarity);
        return switch (this) {
            case FELT_BOOTS -> new FeltBootsItem(properties);
            case GRAPPLING_HOOK -> new GadgetItem(this, properties.durability(HOOK_USES));
            default -> new GadgetItem(this, properties.stacksTo(stack));
        };
    }

    public Item item() {
        return BuiltInRegistries.ITEM.get(Minesla.id(id));
    }

    public ItemStack stack() {
        return new ItemStack(item());
    }

    public boolean is(ItemStack held) {
        return held.is(item());
    }

    public static ItemStack random(RandomSource random) {
        int total = 0;
        for (Gadget each : values()) {
            total += each.weight;
        }
        int roll = random.nextInt(total);
        for (Gadget each : values()) {
            roll -= each.weight;
            if (roll < 0) {
                return each.stack();
            }
        }
        return LOCKPICK.stack();
    }
}
