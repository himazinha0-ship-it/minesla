package dev.minesla.leve.client;

/** Guarda, em cada mob ou bloco, o resultado da última checagem de {@link Visao}. */
public interface Ocultavel {
    int leve$proximaChecagem();

    boolean leve$oculto();

    /** Ponto que estava visível da última vez: quase sempre continua, e um raio só resolve. */
    int leve$pontoVisivel();

    void leve$guardar(int proximaChecagem, boolean oculto, int pontoVisivel);
}
