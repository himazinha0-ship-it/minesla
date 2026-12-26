package dev.minesla.rpg.kingdom.people;

/**
 * Poses que uma pessoa assume em cenas e lutas, em graus. O corpo passa de uma para a outra aos poucos.
 *
 * @see dev.minesla.rpg.client.kingdom.PersonModel
 */
public enum Gesture {
    NONE(0, 0, 0, 0, 0, 0, 0),
    /** Mão estendida para receber ou entregar. */
    REACH(-72, -8, 0, 0, 0, 0, 12),
    /** Olha de perto o que tem na mão. */
    ADMIRE(-98, -34, 0, -50, 26, 0, 24),
    /** Arma erguida acima da cabeça: vem golpe por aí. */
    RAISE(-172, 0, 8, -20, 0, -8, -8),
    /** A espada pousa em um ombro de quem está ajoelhado, e depois no outro. */
    SHOULDER_RIGHT(-58, 20, 0, 0, 0, -8, 22),
    SHOULDER_LEFT(-58, -26, 0, 0, 0, -8, 22),
    /** Reverência com a mão no peito. */
    BOW(-48, -48, 0, 0, 0, -6, 34),
    /** Braços abertos, comemorando ou chamando poder. */
    CHEER(-150, 0, 28, -150, 0, -28, -14),
    /** Escudo ou guarda alta. */
    GUARD(-60, -40, 0, -70, 40, 0, 4),
    /** Puxando a corda do arco. */
    AIM(-90, -6, 0, -88, 36, 0, 0),
    /** Frasco na boca, na mão esquerda. */
    DRINK(-10, 0, 4, -118, 34, 0, -16),
    /** De joelhos, sem forças. */
    KNEEL(-34, -14, 0, -18, 10, 0, 32);

    public final float rightX;
    public final float rightY;
    public final float rightZ;
    public final float leftX;
    public final float leftY;
    public final float leftZ;
    public final float head;

    Gesture(float rightX, float rightY, float rightZ, float leftX, float leftY, float leftZ, float head) {
        this.rightX = rightX;
        this.rightY = rightY;
        this.rightZ = rightZ;
        this.leftX = leftX;
        this.leftY = leftY;
        this.leftZ = leftZ;
        this.head = head;
    }
}
