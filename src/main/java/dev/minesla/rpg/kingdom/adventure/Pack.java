package dev.minesla.rpg.kingdom.adventure;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** O que um aventureiro leva: armadura, bolsa, poções e Coroas. São só nomes e números; os itens nascem quando alguém os vê. */
public final class Pack {
    /** Tipos de item que cabem na bolsa. */
    static final int ROOM = 8;

    private final Map<EquipmentSlot, String> armor = new EnumMap<>(EquipmentSlot.class);
    /** Unidades de cada item, na ordem em que foram guardados. */
    private final Map<String, Integer> goods = new LinkedHashMap<>();
    int coins;
    int potions;

    /** O que alguém daquele nível já teria. As peças de baixo ficam um degrau atrás, para ele ter o que melhorar. */
    static Pack of(Hero hero, RandomSource random) {
        Pack pack = new Pack();
        List<Outfit> ladder = Outfit.fitting(hero).stream().filter(outfit -> outfit.level() <= hero.level).toList();
        for (EquipmentSlot slot : Outfit.SLOTS) {
            if (slot != EquipmentSlot.HEAD || !hero.wearsHat()) {
                int behind = slot == EquipmentSlot.FEET || slot == EquipmentSlot.LEGS ? 1 : 0;
                pack.armor.put(slot, ladder.get(Math.max(0, ladder.size() - 1 - behind)).item(slot));
            }
        }
        pack.coins = 40 + hero.level * 2;
        pack.potions = room(hero);
        for (int i = 0; i < 3; i++) {
            pack.keep(Goods.find(hero.level, random));
        }
        return pack;
    }

    /** Quantas poções de cura ele leva para a estrada. */
    static int room(Hero hero) {
        return 1 + hero.level / 100;
    }

    public int coins() {
        return coins;
    }

    public int potions() {
        return potions;
    }

    public ItemStack armor(EquipmentSlot slot) {
        String item = armor.get(slot);
        return item == null ? ItemStack.EMPTY : Hero.item(item);
    }

    @Nullable String wears(EquipmentSlot slot) {
        return armor.get(slot);
    }

    void wear(EquipmentSlot slot, String item) {
        armor.put(slot, item);
    }

    /** O que tem na bolsa, em lotes inteiros. */
    List<Goods> goods() {
        return goods.keySet().stream().map(Goods::of).filter(each -> each != null && lots(each) > 0).toList();
    }

    int lots(Goods wanted) {
        return goods.getOrDefault(wanted.item(), 0) / wanted.count();
    }

    void keep(Goods found) {
        add(found, found.count());
    }

    void add(Goods found, int units) {
        goods.merge(found.item(), units, Integer::sum);
    }

    /** Tira um lote. Só chame se {@link #lots} for maior que zero. */
    void take(Goods wanted) {
        int left = goods.get(wanted.item()) - wanted.count();
        if (left > 0) {
            goods.put(wanted.item(), left);
        } else {
            goods.remove(wanted.item());
        }
    }

    /** O pagamento e o achado de um trabalho. */
    void earn(Hero hero, boolean dungeon, RandomSource random) {
        coins += 20 + hero.level / 2 + random.nextInt(20 + hero.level / 2);
        keep(Goods.find(hero.level, random));
        if (dungeon) {
            keep(Goods.find(hero.level, random));
        }
    }

    /**
     * Um dia na cidade: vende o que não cabe, compra poções e, se der, uma peça melhor.
     *
     * @return a peça nova, ou {@code null}
     */
    @Nullable String shop(Hero hero) {
        for (Goods extra : new ArrayList<>(goods())) {
            if (goods.size() <= ROOM - 2 && lots(extra) <= 4) {
                continue;
            }
            coins += extra.price() * 2 / 5;
            take(extra);
        }
        potions = Math.max(potions, room(hero));
        String bought = null;
        for (EquipmentSlot slot : Outfit.SLOTS) {
            if (slot == EquipmentSlot.HEAD && hero.wearsHat()) {
                continue;
            }
            List<Outfit> ladder = Outfit.fitting(hero);
            int next = Outfit.rank(hero, slot, armor.get(slot)) + 1;
            if (next < ladder.size() && ladder.get(next).level() <= hero.level && coins >= ladder.get(next).price(slot)) {
                coins -= ladder.get(next).price(slot);
                bought = ladder.get(next).item(slot);
                armor.put(slot, bought);
                break;
            }
        }
        coins = Math.min(coins, 300 + hero.level * 8);
        return bought;
    }

    /** Para os testes. */
    public void dropPotions() {
        potions = 0;
    }

    /** Quem é vencido perde metade das Coroas, as poções e o que estava por cima na bolsa. */
    void lose() {
        coins /= 2;
        potions = 0;
        List<Goods> carried = goods();
        if (!carried.isEmpty()) {
            take(carried.getLast());
        }
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        CompoundTag worn = new CompoundTag();
        armor.forEach((slot, item) -> worn.putString(slot.getName(), item));
        tag.put("armor", worn);
        CompoundTag bag = new CompoundTag();
        goods.forEach(bag::putInt);
        tag.put("goods", bag);
        tag.putInt("coins", coins);
        tag.putInt("potions", potions);
        return tag;
    }

    static Pack load(CompoundTag tag) {
        Pack pack = new Pack();
        CompoundTag worn = tag.getCompound("armor");
        worn.getAllKeys().forEach(slot -> pack.armor.put(EquipmentSlot.byName(slot), worn.getString(slot)));
        CompoundTag bag = tag.getCompound("goods");
        bag.getAllKeys().stream().sorted().forEach(item -> pack.goods.put(item, bag.getInt(item)));
        pack.coins = tag.getInt("coins");
        pack.potions = tag.getInt("potions");
        return pack;
    }
}
