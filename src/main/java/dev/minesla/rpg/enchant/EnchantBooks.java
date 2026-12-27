package dev.minesla.rpg.enchant;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * De onde vêm os livros: baús das dungeons, bosses das missões mais difíceis e prêmio das missões da guilda. Não aparecem na mesa de
 * encantamentos. As dungeons são reconhecidas pelo nome da tabela de saque, então nenhuma tabela precisa citar os livros.
 */
public final class EnchantBooks {
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Minesla.MOD_ID);
    private static final List<Enchant> COMMON = Arrays.stream(Enchant.values()).filter(each -> !each.isUnique()).toList();
    private static final List<Enchant> UNIQUE = Arrays.stream(Enchant.values()).filter(Enchant::isUnique).toList();
    /** Chance de um livro no prêmio de uma missão, em %, do rank F ao S. */
    private static final int[] REWARD = {4, 8, 12, 16, 22, 30, 40};
    private static final String TREASURE = "_treasure";
    /** A qualidade vai de 0 a isto. */
    private static final int BEST = 5;

    private EnchantBooks() {}

    public static void register(IEventBus modBus) {
        MODIFIERS.register("enchanted_books", () -> Loot.CODEC);
        MODIFIERS.register(modBus);
    }

    /** De 0 a 5: decide a chance e os níveis dos livros. */
    private static int quality(DungeonTheme theme) {
        if (theme.rank() != null) {
            return Math.max(0, theme.rank().ordinal() - 1);
        }
        return switch (theme) {
            case FORGOTTEN_CRYPT, ARCANE_TOWER -> 1;
            case INFERNAL_FORGE, CATHEDRAL_OF_ASHES -> 3;
            case VOID_SANCTUARY, BROKEN_OBSERVATORY -> 4;
            default -> 0;
        };
    }

    public static ItemStack book(HolderLookup.Provider registries, Enchant enchant, int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(
                registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchant.key()), level));
    }

    /** Um livro qualquer, menos os únicos. Na melhor qualidade, sai do nível 3 ao 5, ou 2 e 3 nos que vão até 3. */
    static ItemStack roll(HolderLookup.Provider registries, RandomSource random, int quality) {
        Enchant enchant = COMMON.get(random.nextInt(COMMON.size()));
        int level = enchant.maxLevel == 5 ? Math.min(5, 1 + quality) - random.nextInt(3) : 1 + quality / 2 - random.nextInt(2);
        return book(registries, enchant, Math.clamp(level, 1, enchant.maxLevel));
    }

    /** Fim de uma missão da guilda. */
    public static void reward(ServerPlayer player, int rank) {
        RandomSource random = player.getRandom();
        if (random.nextInt(100) >= REWARD[Math.clamp(rank, 0, REWARD.length - 1)]) {
            return;
        }
        ItemStack book = roll(player.registryAccess(), random, Math.clamp(rank - 1, 0, BEST));
        player.sendSystemMessage(Component.translatable("message.minesla.quest_book", book.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        player.getInventory().placeItemBackInInventory(book);
    }

    /** Acrescenta os livros ao que a tabela já sorteou. */
    public static final class Loot extends LootModifier {
        public static final MapCodec<Loot> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, Loot::new));

        public Loot(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            ResourceLocation table = context.getQueriedLootTableId();
            if (!table.getNamespace().equals(Minesla.MOD_ID)) {
                return loot;
            }
            RandomSource random = context.getRandom();
            for (DungeonTheme theme : DungeonTheme.values()) {
                int quality = quality(theme);
                boolean treasure = table.getPath().equals("chests/" + theme.getSerializedName() + TREASURE);
                if (treasure || table.getPath().equals("chests/" + theme.getSerializedName())) {
                    if (random.nextInt(100) < (treasure ? 40 + 10 * quality : 15 + 3 * quality)) {
                        loot.add(roll(context.getLevel().registryAccess(), random, quality));
                    }
                } else if (theme.isQuest() && theme.rank().ordinal() >= GuildRank.A.ordinal()
                        && table.getPath().equals("entities/" + theme.boss().id()) && random.nextInt(100) < (theme.rank() == GuildRank.S ? 25 : 10)) {
                    loot.add(book(context.getLevel().registryAccess(), UNIQUE.get(random.nextInt(UNIQUE.size())), 1));
                }
            }
            return loot;
        }

        @Override
        public MapCodec<? extends IGlobalLootModifier> codec() {
            return CODEC;
        }
    }
}
