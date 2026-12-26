package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/**
 * Uma caravana. Longe dos jogadores é só esta linha de números: onde está no caminho entre duas capitais, o que leva e quantos guardas
 * restam. São duas por posto de fronteira, uma de cada país.
 */
public final class Caravan {
    public static final int COUNT = 8;
    public static final int GUARDS = 3;

    public enum State {
        /** Na estrada. */
        TRAVELING,
        /** Descarregando em uma capital. */
        RESTING,
        /** Assaltada: o país prepara outra. */
        LOST;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** @param price Coroas por {@code count} unidades, antes da variação do mercado */
    public record Goods(ResourceLocation item, int count, int price) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("item", item.toString());
            tag.putInt("count", count);
            tag.putInt("price", price);
            return tag;
        }

        static Goods load(CompoundTag tag) {
            return new Goods(ResourceLocation.parse(tag.getString("item")), tag.getInt("count"), tag.getInt("price"));
        }
    }

    private final int index;
    State state = State.RESTING;
    /** Blocos andados desde a saída da primeira capital do caminho. */
    double along;
    /** Se vai para a segunda capital. */
    boolean outward = true;
    /** Ticks até sair de novo, quando não está na estrada. */
    int left;
    int guards = GUARDS;
    List<Goods> cargo = new ArrayList<>();

    Caravan(int index) {
        this.index = index;
        outward = isFromFirst();
    }

    public int index() {
        return index;
    }

    /** O posto por onde ela passa. */
    public int post() {
        return index % 4;
    }

    private boolean isFromFirst() {
        return index < 4;
    }

    /** O país dono dela. */
    public Country home() {
        return Country.LANDS.get((post() + (isFromFirst() ? 0 : 1)) % 4);
    }

    /** O país para onde ela está indo agora. */
    public Country bound() {
        return Country.LANDS.get((post() + (outward ? 1 : 0)) % 4);
    }

    public Country from() {
        return Country.LANDS.get((post() + (outward ? 0 : 1)) % 4);
    }

    public State state() {
        return state;
    }

    public double along() {
        return along;
    }

    public List<Goods> cargo() {
        return List.copyOf(cargo);
    }

    /** Volta para casa: a que se perdeu sai de lá de novo. */
    void home(double length) {
        outward = isFromFirst();
        along = outward ? 0 : length;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("state", state.name());
        tag.putDouble("along", along);
        tag.putBoolean("outward", outward);
        tag.putInt("left", left);
        tag.putInt("guards", guards);
        ListTag list = new ListTag();
        cargo.forEach(goods -> list.add(goods.save()));
        tag.put("cargo", list);
        return tag;
    }

    void load(CompoundTag tag) {
        state = State.valueOf(tag.getString("state"));
        along = tag.getDouble("along");
        outward = tag.getBoolean("outward");
        left = tag.getInt("left");
        guards = tag.getInt("guards");
        cargo = new ArrayList<>(tag.getList("cargo", Tag.TAG_COMPOUND).stream().map(each -> Goods.load((CompoundTag) each)).toList());
    }
}
