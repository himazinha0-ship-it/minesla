package dev.minesla.rpg.fishing;

import net.minecraft.world.item.Rarity;

/** Quanto um peixe é difícil de achar e de segurar, e quanto rende. */
public enum FishRarity {
    COMMON(52, 15, 35, 8, Rarity.COMMON, new FishingGame.Rules(0.30F, 0.012F, 34, 0.0100F, 0.0060F)),
    UNCOMMON(30, 25, 60, 16, Rarity.UNCOMMON, new FishingGame.Rules(0.27F, 0.017F, 28, 0.0085F, 0.0060F)),
    RARE(14, 60, 120, 45, Rarity.RARE, new FishingGame.Rules(0.26F, 0.021F, 25, 0.0068F, 0.0058F)),
    LEGENDARY(4, 140, 260, 160, Rarity.EPIC, new FishingGame.Rules(0.25F, 0.025F, 22, 0.0062F, 0.0055F));

    final int weight;
    final int shortest;
    final int longest;
    final int xp;
    public final Rarity color;
    final FishingGame.Rules rules;

    FishRarity(int weight, int shortest, int longest, int xp, Rarity color, FishingGame.Rules rules) {
        this.weight = weight;
        this.shortest = shortest;
        this.longest = longest;
        this.xp = xp;
        this.color = color;
        this.rules = rules;
    }

    public FishingGame.Rules rules() {
        return rules;
    }

    /** A Sorte do Mar pesa a favor dos dois mais raros. */
    float weight(float luck) {
        return switch (this) {
            case RARE -> weight + 3 * luck;
            case LEGENDARY -> weight + 1.5F * luck;
            default -> weight;
        };
    }
}
