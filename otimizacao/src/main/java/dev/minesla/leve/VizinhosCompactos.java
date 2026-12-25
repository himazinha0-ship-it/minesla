package dev.minesla.leve;

import com.google.common.collect.ForwardingTable;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Responde "qual é este bloco com a propriedade X valendo Y?" por conta, em vez de guardar uma tabela para cada estado.
 *
 * <p>O jogo cria os estados de um bloco como um contador: a última propriedade muda a cada passo, a penúltima a cada volta
 * da última, e assim por diante. Então o vizinho está sempre a {@code (novo - atual) * passo} posições, e uma única lista
 * por bloco atende todos os estados dele.
 */
public final class VizinhosCompactos<S> extends ForwardingTable<Property<?>, Comparable<?>, S> {
    /** Dados comuns a todos os estados de um bloco. */
    public static final class Bloco {
        private static final Map<Property<?>, Object2IntOpenHashMap<Object>> POSICOES = new IdentityHashMap<>();
        private final Object[] estados;
        private final Property<?>[] propriedades;
        private final Object2IntOpenHashMap<Object>[] posicoes;
        private final int[] passos;

        @SuppressWarnings("unchecked")
        public Bloco(Collection<Property<?>> propriedades, Collection<?> estados) {
            this.estados = estados.toArray();
            this.propriedades = propriedades.toArray(Property<?>[]::new);
            this.posicoes = new Object2IntOpenHashMap[this.propriedades.length];
            this.passos = new int[this.propriedades.length];
            int passo = 1;
            for (int i = this.propriedades.length - 1; i >= 0; i--) {
                this.posicoes[i] = posicoes(this.propriedades[i]);
                this.passos[i] = passo;
                passo *= this.posicoes[i].size();
            }
            if (passo != this.estados.length) {
                throw new IllegalStateException("Quantidade de estados inesperada: " + this.estados.length + ", esperava " + passo);
            }
        }

        private static Object2IntOpenHashMap<Object> posicoes(Property<?> propriedade) {
            synchronized (POSICOES) {
                return POSICOES.computeIfAbsent(propriedade, chave -> {
                    Object2IntOpenHashMap<Object> mapa = new Object2IntOpenHashMap<>();
                    mapa.defaultReturnValue(-1);
                    for (Object valor : chave.getPossibleValues()) {
                        mapa.put(valor, mapa.size());
                    }
                    mapa.trim();
                    return mapa;
                });
            }
        }
    }

    private final Bloco bloco;
    private final int indice;

    public VizinhosCompactos(Bloco bloco, int indice) {
        this.bloco = bloco;
        this.indice = indice;
    }

    @Override
    @SuppressWarnings("unchecked")
    public S get(Object propriedade, Object valor) {
        Bloco bloco = this.bloco;
        Property<?>[] propriedades = bloco.propriedades;
        for (int i = 0; i < propriedades.length; i++) {
            if (propriedades[i] == propriedade) {
                Object2IntOpenHashMap<Object> posicoes = bloco.posicoes[i];
                int novo = posicoes.getInt(valor);
                int passo = bloco.passos[i];
                int atual = indice / passo % posicoes.size();
                // Como no jogo original, o próprio valor atual não conta como vizinho.
                return novo < 0 || novo == atual ? null : (S) bloco.estados[indice + (novo - atual) * passo];
            }
        }
        return null;
    }

    /** Só para outros mods que leiam a tabela inteira; o jogo usa apenas {@link #get}. */
    @Override
    protected Table<Property<?>, Comparable<?>, S> delegate() {
        Table<Property<?>, Comparable<?>, S> tabela = HashBasedTable.create();
        for (Property<?> propriedade : bloco.propriedades) {
            for (Comparable<?> valor : propriedade.getPossibleValues()) {
                S vizinho = get(propriedade, valor);
                if (vizinho != null) {
                    tabela.put(propriedade, valor, vizinho);
                }
            }
        }
        return tabela;
    }
}
