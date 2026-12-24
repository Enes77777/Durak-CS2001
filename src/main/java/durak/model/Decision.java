package durak.model;

/** What a computer player wants to do: play a card (on a target pair when defending), transfer or finish. */
public final class Decision {
    public enum Kind { PLAY, TRANSFER, FINISH }

    private final Kind kind;
    private final Card card;
    private final int targetPair;

    private Decision(Kind kind, Card card, int targetPair) {
        this.kind = kind;
        this.card = card;
        this.targetPair = targetPair;
    }

    /** targetPair is -1 for attacks, or the index of the attack card to beat. */
    public static Decision play(Card card, int targetPair) {
        if (card == null) {
            throw new IllegalArgumentException("card");
        }
        return new Decision(Kind.PLAY, card, targetPair);
    }

    /** The defender passes the attack on with this card. */
    public static Decision transfer(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("card");
        }
        return new Decision(Kind.TRANSFER, card, -1);
    }

    /** "Done" for an attacker, "Take" for the defender. */
    public static Decision finish() {
        return new Decision(Kind.FINISH, null, -1);
    }

    public Kind getKind() {
        return kind;
    }

    public Card getCard() {
        return card;
    }

    public int getTargetPair() {
        return targetPair;
    }
}
